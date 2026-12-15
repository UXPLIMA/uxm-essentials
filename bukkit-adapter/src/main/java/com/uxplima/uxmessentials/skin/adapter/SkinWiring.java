package com.uxplima.uxmessentials.skin.adapter;

import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.bukkit.Server;
import org.bukkit.event.Listener;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.persistence.skin.CachedSkinRepository;
import com.uxplima.uxmessentials.persistence.skin.SkinRepositories;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.SkinSync;
import com.uxplima.uxmessentials.shared.adapter.outbound.skin.HttpClientFetcher;
import com.uxplima.uxmessentials.shared.adapter.outbound.skin.MineSkinService;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.SkinTexture;
import com.uxplima.uxmessentials.skin.adapter.inbound.command.SkinCommand;
import com.uxplima.uxmessentials.skin.adapter.inbound.listener.SkinLoginListener;
import com.uxplima.uxmessentials.skin.adapter.outbound.FloodgateLinks;
import com.uxplima.uxmessentials.skin.adapter.outbound.GeyserBedrockSkins;
import com.uxplima.uxmessentials.skin.adapter.outbound.MineSkinUploads;
import com.uxplima.uxmessentials.skin.adapter.outbound.PaperSkinView;
import com.uxplima.uxmessentials.skin.adapter.outbound.SkinFolderNames;
import com.uxplima.uxmessentials.skin.application.ClearSkin;
import com.uxplima.uxmessentials.skin.application.DescribeSkin;
import com.uxplima.uxmessentials.skin.application.DressBedrockArrival;
import com.uxplima.uxmessentials.skin.application.DressLogin;
import com.uxplima.uxmessentials.skin.application.DropSkin;
import com.uxplima.uxmessentials.skin.application.NamedSkins;
import com.uxplima.uxmessentials.skin.application.PurgeSkinCache;
import com.uxplima.uxmessentials.skin.application.SetSkin;
import com.uxplima.uxmessentials.skin.application.SkinConfig;
import com.uxplima.uxmessentials.skin.application.UpdateSkin;
import com.uxplima.uxmessentials.skin.application.port.BedrockSkins;
import com.uxplima.uxmessentials.skin.application.port.SkinRepository;
import com.uxplima.uxmessentials.skin.application.port.SkinView;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SkinWiring {

    private SkinWiring() {}

    public static Wired wire(
            ModuleContext ctx,
            Persistence persistence,
            Server server,
            BedrockDetector bedrock,
            Path dataFolder,
            Bus bus,
            BiConsumer<UUID, SkinTexture> worn) {
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(bedrock, "bedrock");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(worn, "worn");
        SkinConfig config = SkinConfig.from(ctx.config());
        KernelPorts kernel = ctx.kernel();
        Clock clock = Clock.systemUTC();

        CachedSkinRepository cache = SkinRepositories.cached(persistence);
        SkinRepository repository = SkinSync.repository(cache, bus.publisher(), kernel.log());
        SkinView paper = new PaperSkinView(server, kernel.scheduler());
        SkinView view = (who, texture, model) -> {
            paper.apply(who, texture, model);
            worn.accept(who.uuid(), texture);
        };
        MineSkinService mineSkins = new MineSkinService(
                kernel.scheduler(),
                kernel.log(),
                new HttpClientFetcher(kernel.log(), MineSkinService.GENERATE_TIMEOUT),
                config.mineskinApiKey());
        Path skinFolder = dataFolder.resolve(config.skinFolder());
        MineSkinUploads uploads = new MineSkinUploads(mineSkins, skinFolder, kernel.log());
        SkinFolderNames skinFiles = new SkinFolderNames(skinFolder, kernel.scheduler(), kernel.log(), clock);
        BedrockSkins bedrockSkins = new GeyserBedrockSkins(
                GeyserBedrockSkins.XuidLookup.of(bedrock::xuid),
                new HttpClientFetcher(kernel.log()),
                kernel.log(),
                config.bedrockRetries(),
                () -> config.bedrockSource() && !"none".equals(bedrock.backend()),
                FloodgateLinks.of(server));

        DressLogin dressLogin = new DressLogin(repository, kernel.skins(), bedrockSkins, config, kernel.log());
        NamedSkins names = new NamedSkins(kernel.playerLookup(), dressLogin, kernel.skins());
        SetSkin setSkin = new SetSkin(
                repository,
                kernel.skins(),
                names,
                uploads,
                view,
                kernel.permissions(),
                kernel.cooldowns(),
                kernel.events(),
                config,
                clock);
        SkinCommand command = new SkinCommand(
                setSkin,
                new ClearSkin(repository, dressLogin, view, kernel.events(), clock),
                new UpdateSkin(repository, kernel.skins(), names, bedrockSkins, uploads, view, kernel.events(), clock),
                new DropSkin(repository, dressLogin, view, kernel.playerLookup()),
                new DescribeSkin(repository),
                new PurgeSkinCache(kernel.skins()),
                kernel.playerLookup(),
                skinFiles::get,
                kernel.scheduler(),
                kernel.messages());

        AtomicBoolean dressing = new AtomicBoolean(true);
        SkinLoginListener login = new SkinLoginListener(
                dressLogin, kernel.scheduler(), kernel.log(), config.loginTimeout(), dressing::get, cache::invalidate);
        bus.registry()
                .register(SkinSync.listener(
                        cache, dressLogin, view, kernel.playerLookup(), kernel.scheduler(), dressing::get));
        bus.registry().registerPlayerCacheDrop(cache::invalidateAll);

        DressBedrockArrival bedrockArrival = new DressBedrockArrival(repository, dressLogin, view, config);
        Consumer<PlayerRef> bedrockArrived = player -> kernel.scheduler().async(() -> {
            if (dressing.get()) {
                bedrockArrival.arrived(player);
            }
        });

        return new Wired(List.of(command), List.of(login), repository, bedrockArrived, () -> dressing.set(false));
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            SkinRepository repository,
            Consumer<PlayerRef> bedrockArrived,
            Runnable stop) {
        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(repository, "repository");
            Objects.requireNonNull(bedrockArrived, "bedrockArrived");
            Objects.requireNonNull(stop, "stop");
        }
    }
}
