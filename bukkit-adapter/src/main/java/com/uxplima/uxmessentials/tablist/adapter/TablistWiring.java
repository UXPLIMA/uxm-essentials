package com.uxplima.uxmessentials.tablist.adapter;

import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.communication.adapter.outbound.ChatMetaSources;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.AnimationRegistry;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.ReaderText;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.tablist.adapter.inbound.listener.TablistConnectionListener;
import com.uxplima.uxmessentials.tablist.adapter.outbound.BukkitMojangProfileSource;
import com.uxplima.uxmessentials.tablist.adapter.outbound.ReaderNames;
import com.uxplima.uxmessentials.tablist.adapter.outbound.TablistRenderTask;
import com.uxplima.uxmessentials.tablist.adapter.outbound.TablistRenderer;
import com.uxplima.uxmessentials.tablist.adapter.outbound.TablistSkinResolver;
import com.uxplima.uxmessentials.tablist.adapter.outbound.TablistSuppression;
import com.uxplima.uxmlib.packet.tablist.PlayerInfoPackets;
import com.uxplima.uxmlib.packet.tablist.TabListPackets;
import com.uxplima.uxmlib.packet.tablist.internal.NmsTabListPackets;
import com.uxplima.uxmlib.pipeline.ChannelResolver;
import com.uxplima.uxmlib.pipeline.PacketListenerRegistry;
import com.uxplima.uxmlib.pipeline.PacketPipeline;
import com.uxplima.uxmlib.pipeline.PacketSender;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TablistWiring {

    private static final String MODULE_DIR = "modules/tablist";

    private TablistWiring() {}

    public static Wired wire(Plugin plugin, ModuleContext ctx) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        KernelPorts kernel = ctx.kernel();
        Path dir = plugin.getDataFolder().toPath().resolve(MODULE_DIR);
        TablistSettings settings = new TablistSettings(dir, kernel.log());
        AtomicBoolean running = new AtomicBoolean(true);

        AnimationRegistry animations = new AnimationRegistry(settings.animations());

        TabListPackets packets = new NmsTabListPackets(new PacketSender(new ChannelResolver()));
        TablistSkinResolver skinResolver = new TablistSkinResolver(
                new BukkitMojangProfileSource(kernel.skins(), kernel.playerLookup()), kernel.scheduler());

        PacketListenerRegistry suppressRegistry = new PacketListenerRegistry();
        PacketPipeline suppressPipeline = new PacketPipeline(
                new ChannelResolver(),
                suppressRegistry,
                "uxmessentials:tablist-suppress",
                fault -> kernel.log().error("tablist suppress listener fault", fault));
        TablistSuppression suppression = new TablistSuppression(
                new ConnectionGate(suppressPipeline),
                suppressRegistry,
                packets,
                Bukkit::getOnlinePlayers,
                kernel.log());
        PacketListenerRegistry namesRegistry = new PacketListenerRegistry();
        PacketPipeline namesPipeline = new PacketPipeline(
                new ChannelResolver(),
                namesRegistry,
                "uxmessentials:tablist-names",
                fault -> kernel.log().error("tablist names listener fault", fault));
        ReaderNames readerNames = new ReaderNames(
                ReaderText.forServer(ChatMetaSources.affixes(plugin.getServer())),
                HudText::languageOf,
                new NamesGate(namesPipeline),
                namesRegistry,
                packets instanceof PlayerInfoPackets batch ? batch : null,
                kernel.log());
        TablistRenderer renderer = new TablistRenderer(
                settings::formats,
                animations,
                packets,
                skinResolver,
                Bukkit::getOnlinePlayers,
                kernel.scheduler(),
                suppression,
                readerNames);
        TablistRenderTask renderTask = new TablistRenderTask(
                kernel.scheduler(), renderer, animations, kernel.log(), settings::refreshInterval, running::get);
        Runnable reload = () -> {
            settings.reload();
            animations.replace(settings.animations());
            renderTask.refreshNow();
        };

        List<CommandRegistration> commands = List.of();
        List<Listener> listeners = List.of(new TablistConnectionListener(renderer));
        return new Wired(commands, listeners, renderer, renderTask, running, kernel.scheduler(), reload);
    }

    private record NamesGate(PacketPipeline pipeline) implements ReaderNames.Gate {

        private NamesGate {
            Objects.requireNonNull(pipeline, "pipeline");
        }

        @Override
        public boolean inject(Player viewer) {
            return pipeline.inject(viewer);
        }

        @Override
        public boolean eject(Player viewer) {
            return pipeline.eject(viewer);
        }
    }

    private record ConnectionGate(PacketPipeline pipeline) implements TablistSuppression.ConnectionGate {

        private ConnectionGate {
            Objects.requireNonNull(pipeline, "pipeline");
        }

        @Override
        public boolean inject(Player viewer) {
            return pipeline.inject(viewer);
        }

        @Override
        public boolean eject(Player viewer) {
            return pipeline.eject(viewer);
        }
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            TablistRenderer renderer,
            TablistRenderTask renderTask,
            AtomicBoolean running,
            Scheduler scheduler,
            Runnable reload) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(renderer, "renderer");
            Objects.requireNonNull(renderTask, "renderTask");
            Objects.requireNonNull(running, "running");
            Objects.requireNonNull(scheduler, "scheduler");
            Objects.requireNonNull(reload, "reload");
        }

        public void startBackgroundWork() {
            renderTask.start();
        }

        public void stop() {
            running.set(false);
            scheduler.onGlobal(() -> {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    PlayerRef ref = BukkitRefs.toRef(player);
                    scheduler.onEntity(ref, () -> {
                        Player live = Bukkit.getPlayer(ref.uuid());
                        if (live != null && live.isOnline()) {
                            renderer.clear(live);
                        }
                    });
                }
            });
        }
    }
}
