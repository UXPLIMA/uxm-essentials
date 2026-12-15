package com.uxplima.uxmessentials.holograms.adapter;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.uxmessentials.holograms.adapter.inbound.command.HologramCommands;
import com.uxplima.uxmessentials.holograms.adapter.inbound.gui.HologramEditorSubLayouts;
import com.uxplima.uxmessentials.holograms.adapter.inbound.gui.HologramEditorView;
import com.uxplima.uxmessentials.holograms.adapter.inbound.gui.HologramListMenu;
import com.uxplima.uxmessentials.holograms.adapter.inbound.listener.DamageIndicatorListener;
import com.uxplima.uxmessentials.holograms.adapter.inbound.listener.HologramAimListener;
import com.uxplima.uxmessentials.holograms.adapter.inbound.listener.HologramClickHandler;
import com.uxplima.uxmessentials.holograms.adapter.inbound.listener.HologramQuitListener;
import com.uxplima.uxmessentials.holograms.adapter.outbound.DamageIndicatorConfig;
import com.uxplima.uxmessentials.holograms.adapter.outbound.EventDrivenNpcLocator;
import com.uxplima.uxmessentials.holograms.adapter.outbound.HologramPageState;
import com.uxplima.uxmessentials.holograms.adapter.outbound.HologramRefreshTask;
import com.uxplima.uxmessentials.holograms.adapter.outbound.HologramSymbols;
import com.uxplima.uxmessentials.holograms.adapter.outbound.HologramViewerText;
import com.uxplima.uxmessentials.holograms.adapter.outbound.HologramViewers;
import com.uxplima.uxmessentials.holograms.adapter.outbound.PacketHologramView;
import com.uxplima.uxmessentials.holograms.application.AddHologramAction;
import com.uxplima.uxmessentials.holograms.application.AddHologramLine;
import com.uxplima.uxmessentials.holograms.application.AddHologramPage;
import com.uxplima.uxmessentials.holograms.application.CenterHologram;
import com.uxplima.uxmessentials.holograms.application.ClearHologramActions;
import com.uxplima.uxmessentials.holograms.application.CopyHologram;
import com.uxplima.uxmessentials.holograms.application.CreateHologram;
import com.uxplima.uxmessentials.holograms.application.DeleteHologram;
import com.uxplima.uxmessentials.holograms.application.DescribeHologram;
import com.uxplima.uxmessentials.holograms.application.InsertHologramAction;
import com.uxplima.uxmessentials.holograms.application.InsertHologramLine;
import com.uxplima.uxmessentials.holograms.application.LinkHologramToNpc;
import com.uxplima.uxmessentials.holograms.application.ListHologramActions;
import com.uxplima.uxmessentials.holograms.application.ListHologramPages;
import com.uxplima.uxmessentials.holograms.application.ListHolograms;
import com.uxplima.uxmessentials.holograms.application.ManageHologramBlacklist;
import com.uxplima.uxmessentials.holograms.application.ManageHologramViewer;
import com.uxplima.uxmessentials.holograms.application.MoveHologram;
import com.uxplima.uxmessentials.holograms.application.MoveHologramAction;
import com.uxplima.uxmessentials.holograms.application.NearbyHolograms;
import com.uxplima.uxmessentials.holograms.application.RemoveHologramAction;
import com.uxplima.uxmessentials.holograms.application.RemoveHologramLine;
import com.uxplima.uxmessentials.holograms.application.RemoveHologramPage;
import com.uxplima.uxmessentials.holograms.application.RotateHologram;
import com.uxplima.uxmessentials.holograms.application.ScopedHologramView;
import com.uxplima.uxmessentials.holograms.application.SetHologramAction;
import com.uxplima.uxmessentials.holograms.application.SetHologramAppearance;
import com.uxplima.uxmessentials.holograms.application.SetHologramClickCommand;
import com.uxplima.uxmessentials.holograms.application.SetHologramGrowUp;
import com.uxplima.uxmessentials.holograms.application.SetHologramLeaderboard;
import com.uxplima.uxmessentials.holograms.application.SetHologramLine;
import com.uxplima.uxmessentials.holograms.application.SetHologramModel;
import com.uxplima.uxmessentials.holograms.application.SetHologramRefresh;
import com.uxplima.uxmessentials.holograms.application.SetHologramScope;
import com.uxplima.uxmessentials.holograms.application.SetHologramVisibility;
import com.uxplima.uxmessentials.holograms.application.TeleportToHologram;
import com.uxplima.uxmessentials.holograms.application.UnlinkHologramFromNpc;
import com.uxplima.uxmessentials.holograms.application.port.HologramRepository;
import com.uxplima.uxmessentials.holograms.application.port.HologramView;
import com.uxplima.uxmessentials.holograms.application.port.LinkedNpcLocator;
import com.uxplima.uxmessentials.holograms.domain.Hologram;
import com.uxplima.uxmessentials.holograms.domain.HologramName;
import com.uxplima.uxmessentials.holograms.domain.HologramsMessageKey;
import com.uxplima.uxmessentials.npc.application.port.NpcRepository;
import com.uxplima.uxmessentials.persistence.holograms.HologramRepositories;
import com.uxplima.uxmessentials.persistence.npc.NpcRepositories;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.outbound.EngineLog;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BlockedCommands;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BukkitClickActionRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BukkitClickCommandRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.BukkitServerConnector;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickActionRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.ClickCommandRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.action.FilteredClickCommandRunner;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.NetworkConfig;
import com.uxplima.uxmessentials.shared.adapter.outbound.event.InProcessDomainEventPublisher;
import com.uxplima.uxmessentials.shared.adapter.outbound.miniplaceholders.MiniPlaceholdersSupport;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import com.uxplima.uxmessentials.shared.adapter.outbound.teleport.BukkitDirectTeleporter;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.ClickActionEconomy;
import com.uxplima.uxmessentials.shared.application.port.DirectTeleporter;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.DomainEvent;
import com.uxplima.uxmessentials.shared.domain.LocalServer;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.hologram.HologramManager;
import com.uxplima.uxmlib.item.SerializedItems;
import com.uxplima.uxmlib.menu.EntityEditorLayout;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.packet.display.HologramPackets;
import com.uxplima.uxmlib.packet.display.PacketHologramClicks;
import com.uxplima.uxmlib.packet.display.internal.NmsHologramPackets;
import com.uxplima.uxmlib.pipeline.ChannelResolver;
import com.uxplima.uxmlib.pipeline.PacketSender;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.text.style.Theme;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class HologramsWiring {

    private HologramsWiring() {}

    private static final Duration REFRESH_BASE = Duration.ofSeconds(1);

    private static final int REFRESH_BASE_TICKS = 20;

    private static final double DEFAULT_CLICK_REACH = 12.0;

    private static final int DEFAULT_PLACEHOLDER_REFRESH_TICKS = 40;

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus bus,
            NetworkConfig network,
            com.uxplima.uxmessentials.holograms.application.port.LeaderboardProviders leaderboards,
            Optional<ClickActionEconomy> economy,
            GuiText guiText,
            Supplier<Theme> theme,
            GuiLayouts guiLayouts,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings,
            BedrockDetector bedrock,
            com.uxplima.uxmessentials.shared.adapter.outbound.board.BoardHeads boardHeads) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(leaderboards, "leaderboards");
        Objects.requireNonNull(boardHeads, "boardHeads");
        Objects.requireNonNull(economy, "economy");
        Objects.requireNonNull(guiText, "guiText");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        KernelPorts kernel = ctx.kernel();
        com.uxplima.uxmessentials.persistence.holograms.CachedHologramRepository cached =
                HologramRepositories.cachedConcrete(persistence);
        HologramRepository repository =
                com.uxplima.uxmessentials.shared.adapter.outbound.bus.HologramSync.repository(cached, bus.publisher());
        new HologramManager(plugin.getName()).adoptUnownedLeftovers().sweepLeftoversAsTheyLoad(plugin);
        HologramPageState pageState = new HologramPageState();
        HologramSymbols symbols = HologramSymbols.fromConfig(ctx.config());
        Function<UUID, UnaryOperator<String>> perViewerBridge =
                viewer -> symbols.wrap(PlaceholderApiSupport.markupBridge(viewer));
        HologramViewerText viewerText = new HologramViewerText(
                perViewerBridge,
                MiniMessage.miniMessage(),
                MiniPlaceholdersSupport::globalResolver,
                boardHeads,
                pageState);
        HologramViewers viewers =
                new HologramViewers(kernel.permissions(), repository::manualViewers, repository::blacklisted);
        com.uxplima.uxmessentials.persistence.npc.CachedNpcRepository npcCache =
                NpcRepositories.cachedConcrete(persistence);
        NpcRepository npcRepository = npcCache;
        RendererHolder rendererHolder = new RendererHolder();
        LocalServer local = network.localServer();
        EventDrivenNpcLocator npcLocator =
                new EventDrivenNpcLocator(npcRepository, local, rendererHolder::reanchor, rendererHolder::rescope);
        ClickCommandRunner commandRunner = new FilteredClickCommandRunner(
                new BukkitClickCommandRunner(), BlockedCommands.of(List.of()), kernel.log());
        BukkitServerConnector connector = new BukkitServerConnector(plugin, kernel.log());
        ClickActionRunner actionRunner = new BukkitClickActionRunner(
                commandRunner,
                connector,
                kernel.scheduler(),
                kernel.permissions(),
                economy,
                kernel.messages(),
                HologramsMessageKey.HOLOGRAM_ACTION_COST_DENIED,
                SerializedItems::decode,
                kernel.log(),
                bedrock);
        PaperScheduler frames = new PaperScheduler(plugin);
        PacketHologramClicks clicks = new PacketHologramClicks(frames);
        plugin.getServer().getPluginManager().registerEvents(clicks, plugin);
        HologramClickHandler clickHandler = new HologramClickHandler(
                repository::find, rendererHolder::cyclePage, actionRunner, System::currentTimeMillis);
        HologramPackets packets = new NmsHologramPackets(new PacketSender(new ChannelResolver()));
        PacketHologramView renderer = new PacketHologramView(
                packets,
                frames,
                kernel.scheduler(),
                kernel.log(),
                viewerText,
                symbols.wrap(PlaceholderApiSupport.globalMarkupBridge()),
                viewers,
                npcLocator,
                leaderboards,
                pageState,
                clicks,
                clickHandler);
        HologramView view = new ScopedHologramView(renderer, local, npcLocator);
        rendererHolder.set(renderer, view, repository);
        bus.registry()
                .register(com.uxplima.uxmessentials.shared.adapter.outbound.bus.HologramSync.listener(
                        cached, view, kernel.scheduler()));
        bus.registry()
                .registerResync(
                        com.uxplima.uxmessentials.shared.adapter.outbound.bus.HologramSync.resync(cached, view));
        bus.registry()
                .register(com.uxplima.uxmessentials.shared.adapter.outbound.bus.HologramSync.npcListener(
                        npcCache, npcLocator, kernel.scheduler()));
        bus.registry()
                .registerResync(com.uxplima.uxmessentials.shared.adapter.outbound.bus.HologramSync.npcResync(
                        npcCache, npcLocator));
        InProcessDomainEventPublisher events = (InProcessDomainEventPublisher) kernel.events();
        Consumer<DomainEvent> npcSubscriber = npcLocator;
        events.subscribe(npcSubscriber);
        Notifier notifier = new Notifier(kernel.messages(), kernel.messageSink());
        HologramServices services = assemble(kernel, repository, view, notifier, npcLocator, local);
        HologramQuitListener quitListener = new HologramQuitListener(renderer);
        plugin.getServer().getPluginManager().registerEvents(quitListener, plugin);
        HologramAimListener aimListener = new HologramAimListener(
                renderer::aimedAt, clickHandler, ctx.config().getDouble("click-reach", DEFAULT_CLICK_REACH));
        plugin.getServer().getPluginManager().registerEvents(aimListener, plugin);
        DamageIndicatorConfig damageIndicators = DamageIndicatorConfig.fromConfig(ctx.config(), kernel.log());
        if (damageIndicators.enabled()) {
            plugin.getServer()
                    .getPluginManager()
                    .registerEvents(
                            new DamageIndicatorListener(damageIndicators, kernel.scheduler(), frames, packets), plugin);
        }
        AutoCloseable refreshTask = scheduleRefresh(
                kernel.scheduler(), repository, renderer, kernel.log(), placeholderRefreshTicks(ctx, kernel.log()));
        java.util.function.Supplier<java.util.List<String>> hologramNames = () -> repository.all().stream()
                .map(hologram -> hologram.name().value())
                .toList();
        java.util.function.Supplier<java.util.List<String>> npcNames = () ->
                npcRepository.all().stream().map(npc -> npc.name().value()).toList();
        HologramEditorSubLayouts subLayouts = HologramEditorSubLayouts.load(
                plugin.getDataFolder().toPath(), "holograms", "hologram-editor", kernel.log());
        com.uxplima.uxmlib.menu.property.colour.ColourPickerLayout colourPicker =
                com.uxplima.uxmlib.menu.property.colour.ColourPickerLayout.load(
                        plugin.getDataFolder().toPath(), EngineLog.of(kernel.log()));
        EntityEditorLayout editorLayout =
                guiLayouts.loadEntityEditor("holograms", "hologram-editor", editorCodeDefault());
        HologramListMenu[] listHolder = new HologramListMenu[1];
        HologramEditorView editorView = new HologramEditorView(
                menus,
                guiText,
                theme,
                new PaperScheduler(plugin),
                repository,
                services,
                textInput,
                kernel.playerLookup(),
                kernel.messages(),
                editorLayout,
                subLayouts,
                colourPicker,
                (player, viewer) -> listHolder[0].open(player));
        HologramListMenu listMenu =
                new HologramListMenu(menus, kernel.scheduler(), repository, services, textInput, editorView);
        listHolder[0] = listMenu;
        listMenu.register(menuBindings, plugin.getDataFolder().toPath(), kernel.log());
        return new Wired(
                HologramCommands.all(
                        services,
                        kernel.messages(),
                        hologramNames,
                        npcNames,
                        listMenu,
                        kernel.scheduler(),
                        kernel.playerLookup()),
                renderer,
                view,
                repository,
                services,
                refreshTask,
                events,
                npcSubscriber,
                connector,
                listMenu,
                List.of(clicks, quitListener, aimListener),
                cached);
    }

    private static final List<Integer> EDITOR_PROPERTY_SLOTS = List.of(
            10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42,
            43, 46, 47, 48);

    private static EntityEditorLayout editorCodeDefault() {
        return new EntityEditorLayout(
                6,
                EDITOR_PROPERTY_SLOTS,
                49,
                java.util.OptionalInt.of(53),
                org.bukkit.Material.FEATHER,
                org.bukkit.Material.BARRIER,
                org.bukkit.Material.GRAY_STAINED_GLASS_PANE);
    }

    private static final class RendererHolder {

        private @Nullable PacketHologramView renderer;
        private @Nullable HologramView view;
        private @Nullable HologramRepository stored;

        void set(PacketHologramView renderer, HologramView view, HologramRepository stored) {
            this.renderer = Objects.requireNonNull(renderer, "renderer");
            this.view = Objects.requireNonNull(view, "view");
            this.stored = Objects.requireNonNull(stored, "stored");
        }

        void reanchor(String npcName) {
            PacketHologramView current = renderer;
            if (current != null) {
                current.reanchorLinkedTo(npcName);
            }
        }

        void rescope(String npcName) {
            HologramView current = view;
            HologramRepository holograms = stored;
            if (current == null || holograms == null) {
                return;
            }
            for (Hologram hologram : holograms.all()) {
                if (npcName.equals(hologram.linkedNpcName())) {
                    current.render(hologram);
                }
            }
        }

        void cyclePage(Player viewer, HologramName name) {
            PacketHologramView current = renderer;
            if (current != null) {
                current.cyclePage(viewer, name);
            }
        }
    }

    private static int placeholderRefreshTicks(ModuleContext ctx, Logger log) {
        int ticks = ctx.config().getInt("placeholder-refresh-ticks", DEFAULT_PLACEHOLDER_REFRESH_TICKS);
        if (ticks < 0) {
            log.warn(
                    "holograms placeholder-refresh-ticks is {}, below 0; using {}",
                    ticks,
                    DEFAULT_PLACEHOLDER_REFRESH_TICKS);
            return DEFAULT_PLACEHOLDER_REFRESH_TICKS;
        }
        return ticks;
    }

    private static AutoCloseable scheduleRefresh(
            Scheduler scheduler,
            HologramRepository repository,
            PacketHologramView renderer,
            Logger log,
            int placeholderTicks) {
        HologramRefreshTask task =
                new HologramRefreshTask(repository::all, renderer::refresh, log, REFRESH_BASE_TICKS, placeholderTicks);
        return scheduler.repeatGlobal(task::tick, REFRESH_BASE, REFRESH_BASE);
    }

    private static HologramServices assemble(
            KernelPorts kernel,
            HologramRepository repository,
            HologramView renderer,
            Notifier notifier,
            LinkedNpcLocator npcLocator,
            LocalServer local) {
        Clock clock = Clock.systemUTC();
        DirectTeleporter teleporter = new BukkitDirectTeleporter(kernel.scheduler(), kernel.log());
        return new HologramServices(
                new CreateHologram(repository, renderer, notifier, kernel.events(), clock),
                new DeleteHologram(repository, renderer, notifier, kernel.events()),
                new ListHolograms(repository, notifier),
                new AddHologramLine(repository, renderer, notifier),
                new SetHologramLine(repository, renderer, notifier),
                new InsertHologramLine(repository, renderer, notifier),
                new RemoveHologramLine(repository, renderer, notifier),
                new MoveHologram(repository, renderer, notifier),
                new CenterHologram(repository, renderer, notifier),
                new TeleportToHologram(repository, teleporter, notifier),
                new CopyHologram(repository, renderer, notifier),
                new RotateHologram(repository, renderer, notifier),
                new DescribeHologram(repository, notifier),
                new NearbyHolograms(repository, notifier),
                new SetHologramAppearance(repository, renderer, notifier),
                new SetHologramRefresh(repository, renderer, notifier),
                new SetHologramVisibility(repository, renderer, notifier),
                new ManageHologramViewer(repository, renderer, notifier),
                new SetHologramModel(repository, renderer, notifier),
                new SetHologramClickCommand(repository, renderer, notifier),
                new SetHologramLeaderboard(repository, renderer, notifier),
                new LinkHologramToNpc(repository, renderer, notifier, npcLocator),
                new UnlinkHologramFromNpc(repository, renderer, notifier),
                new AddHologramPage(repository, renderer, notifier),
                new RemoveHologramPage(repository, renderer, notifier),
                new ListHologramPages(repository, notifier),
                new SetHologramGrowUp(repository, renderer, notifier),
                new ManageHologramBlacklist(repository, renderer, notifier),
                new AddHologramAction(repository, renderer, notifier),
                new InsertHologramAction(repository, renderer, notifier),
                new SetHologramAction(repository, notifier),
                new MoveHologramAction(repository, notifier),
                new RemoveHologramAction(repository, renderer, notifier),
                new ClearHologramActions(repository, renderer, notifier),
                new ListHologramActions(repository, notifier),
                new SetHologramScope(repository, renderer, notifier, local));
    }

    public record Wired(
            List<CommandRegistration> commands,
            PacketHologramView renderer,
            HologramView view,
            HologramRepository repository,
            HologramServices services,
            AutoCloseable refreshTask,
            InProcessDomainEventPublisher events,
            Consumer<DomainEvent> npcSubscriber,
            BukkitServerConnector connector,
            HologramListMenu listMenu,
            List<Listener> listeners,
            com.uxplima.uxmessentials.persistence.holograms.CachedHologramRepository cache) {

        public Wired {
            commands = List.copyOf(commands);
            Objects.requireNonNull(renderer, "renderer");
            Objects.requireNonNull(view, "view");
            Objects.requireNonNull(repository, "repository");
            Objects.requireNonNull(services, "services");
            Objects.requireNonNull(refreshTask, "refreshTask");
            Objects.requireNonNull(events, "events");
            Objects.requireNonNull(npcSubscriber, "npcSubscriber");
            Objects.requireNonNull(connector, "connector");
            Objects.requireNonNull(listMenu, "listMenu");
            listeners = List.copyOf(listeners);
        }

        public void spawnStored() {
            for (Hologram hologram : repository.all()) {
                view.render(hologram);
            }
        }

        public void stop() {
            events.unsubscribe(npcSubscriber);
            closeQuietly(refreshTask);
            connector.close();
            listeners.forEach(HandlerList::unregisterAll);
            renderer.despawnAll();
        }

        private static void closeQuietly(@Nullable AutoCloseable task) {
            if (task == null) {
                return;
            }
            try {
                task.close();
            } catch (Exception cancellation) {
                // ignored
            }
        }
    }
}
