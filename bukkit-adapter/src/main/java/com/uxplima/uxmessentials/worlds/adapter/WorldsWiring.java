package com.uxplima.uxmessentials.worlds.adapter;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.persistence.worlds.CachedWorldRepository;
import com.uxplima.uxmessentials.persistence.worlds.WorldRepositories;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.NetworkConfig;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.WorldSync;
import com.uxplima.uxmessentials.shared.adapter.outbound.event.InProcessDomainEventPublisher;
import com.uxplima.uxmessentials.shared.adapter.outbound.hop.CrossServerHops;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.RepositoryWorldsPlaceholders;
import com.uxplima.uxmessentials.shared.adapter.outbound.papi.WorldsPlaceholders;
import com.uxplima.uxmessentials.shared.application.hop.port.HopGate;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.DomainEvent;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.network.WorldChanged;
import com.uxplima.uxmessentials.teleport.application.TeleportEngine;
import com.uxplima.uxmessentials.teleport.application.TeleportHopGate;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import com.uxplima.uxmessentials.worlds.adapter.inbound.command.WorldCommands;
import com.uxplima.uxmessentials.worlds.adapter.inbound.gui.WorldCreateMenu;
import com.uxplima.uxmessentials.worlds.adapter.inbound.gui.WorldGenerationMenu;
import com.uxplima.uxmessentials.worlds.adapter.inbound.gui.WorldGridMenu;
import com.uxplima.uxmessentials.worlds.adapter.inbound.gui.WorldListMenu;
import com.uxplima.uxmessentials.worlds.adapter.inbound.gui.WorldMainMenu;
import com.uxplima.uxmessentials.worlds.adapter.inbound.listener.AnimalSpawnListener;
import com.uxplima.uxmessentials.worlds.adapter.inbound.listener.ForceGamemodeListener;
import com.uxplima.uxmessentials.worlds.adapter.inbound.listener.VoidRescueListener;
import com.uxplima.uxmessentials.worlds.adapter.inbound.listener.WorldAccessListener;
import com.uxplima.uxmessentials.worlds.adapter.inbound.listener.WorldPortalListener;
import com.uxplima.uxmessentials.worlds.adapter.outbound.BukkitChunkGenSource;
import com.uxplima.uxmessentials.worlds.adapter.outbound.BukkitGameRuleCatalog;
import com.uxplima.uxmessentials.worlds.adapter.outbound.BukkitSpawnSafety;
import com.uxplima.uxmessentials.worlds.adapter.outbound.BukkitWorldArchive;
import com.uxplima.uxmessentials.worlds.adapter.outbound.BukkitWorldEngine;
import com.uxplima.uxmessentials.worlds.adapter.outbound.BukkitWorldPregen;
import com.uxplima.uxmessentials.worlds.adapter.outbound.BukkitWorldSettingApplier;
import com.uxplima.uxmessentials.worlds.adapter.outbound.BukkitWorldTeleporter;
import com.uxplima.uxmessentials.worlds.adapter.outbound.ChunkGenSource;
import com.uxplima.uxmessentials.worlds.adapter.outbound.ForcedWorldEntryMarker;
import com.uxplima.uxmessentials.worlds.adapter.outbound.InFlightScheduler;
import com.uxplima.uxmessentials.worlds.adapter.outbound.InMemoryPendingDeletionRegistry;
import com.uxplima.uxmessentials.worlds.adapter.outbound.InMemoryPendingRestoreRegistry;
import com.uxplima.uxmessentials.worlds.adapter.outbound.WorldArchiver;
import com.uxplima.uxmessentials.worlds.adapter.outbound.WorldAutoUnloadSweep;
import com.uxplima.uxmessentials.worlds.adapter.outbound.WorldGeneratorResolver;
import com.uxplima.uxmessentials.worlds.adapter.outbound.WorldServerAdoption;
import com.uxplima.uxmessentials.worlds.adapter.outbound.api.WorldApiWrites;
import com.uxplima.uxmessentials.worlds.application.ApplyWorldSettingsOnLoad;
import com.uxplima.uxmessentials.worlds.application.BackupWorld;
import com.uxplima.uxmessentials.worlds.application.ClaimWorld;
import com.uxplima.uxmessentials.worlds.application.CreateWorld;
import com.uxplima.uxmessentials.worlds.application.DeleteWorld;
import com.uxplima.uxmessentials.worlds.application.ImportWorld;
import com.uxplima.uxmessentials.worlds.application.ListBackups;
import com.uxplima.uxmessentials.worlds.application.ListWorlds;
import com.uxplima.uxmessentials.worlds.application.LoadWorld;
import com.uxplima.uxmessentials.worlds.application.PregenWorld;
import com.uxplima.uxmessentials.worlds.application.ReconcileWorldsOnEnable;
import com.uxplima.uxmessentials.worlds.application.ResolvePortalDestination;
import com.uxplima.uxmessentials.worlds.application.ResolveVoidRescue;
import com.uxplima.uxmessentials.worlds.application.RestoreWorld;
import com.uxplima.uxmessentials.worlds.application.SetGamerule;
import com.uxplima.uxmessentials.worlds.application.SetWorldAlias;
import com.uxplima.uxmessentials.worlds.application.SetWorldProperty;
import com.uxplima.uxmessentials.worlds.application.SetWorldServer;
import com.uxplima.uxmessentials.worlds.application.SetWorldSpawn;
import com.uxplima.uxmessentials.worlds.application.UnloadWorld;
import com.uxplima.uxmessentials.worlds.application.UnregisterWorld;
import com.uxplima.uxmessentials.worlds.application.WorldAccessPolicy;
import com.uxplima.uxmessentials.worlds.application.WorldHopResolver;
import com.uxplima.uxmessentials.worlds.application.WorldHops;
import com.uxplima.uxmessentials.worlds.application.WorldInfo;
import com.uxplima.uxmessentials.worlds.application.WorldTeleportService;
import com.uxplima.uxmessentials.worlds.application.WorldsSettings;
import com.uxplima.uxmessentials.worlds.application.port.GameRuleCatalog;
import com.uxplima.uxmessentials.worlds.application.port.RescueTargets;
import com.uxplima.uxmessentials.worlds.application.port.WorldEntryFee;
import com.uxplima.uxmessentials.worlds.application.port.WorldPregen;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import com.uxplima.uxmessentials.worlds.application.port.WorldSettingApplier;
import com.uxplima.uxmessentials.worlds.domain.NetworkWorld;
import com.uxplima.uxmessentials.worlds.domain.event.WorldCreated;
import com.uxplima.uxmessentials.worlds.domain.event.WorldLoaded;
import com.uxplima.uxmessentials.worlds.domain.event.WorldSettingChanged;
import com.uxplima.uxmlib.gui.input.TextInput;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorldsWiring {

    private static final Duration DRAIN_TIMEOUT = Duration.ofSeconds(5);

    private WorldsWiring() {}

    public static Wired wire(
            ModuleContext ctx,
            Persistence persistence,
            Bus bus,
            Server server,
            InProcessDomainEventPublisher events,
            TeleportEngine teleportEngine,
            WorldEntryFee entryFee,
            GuiLayouts guiLayouts,
            TextInput textInput,
            Menus menus,
            MenuBindings menuBindings,
            RescueTargets rescueTargets,
            CrossServerHops hops,
            boolean networkEnabled,
            NetworkPresence presence,
            Path dataFolder) {
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(events, "events");
        Objects.requireNonNull(teleportEngine, "teleportEngine");
        Objects.requireNonNull(entryFee, "entryFee");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        Objects.requireNonNull(rescueTargets, "rescueTargets");
        Objects.requireNonNull(hops, "hops");
        Objects.requireNonNull(presence, "presence");
        Objects.requireNonNull(dataFolder, "dataFolder");
        KernelPorts kernel = ctx.kernel();

        String localName = hops.server();
        String scope = WorldScope.of(networkEnabled, localName);
        CachedWorldRepository cache = WorldRepositories.cachedConcrete(persistence, scope);
        cache.all();
        bus.registry().registerResync(cache::reloadAll);
        bus.registry().register(WorldSync.listener(() -> kernel.scheduler().async(cache::reloadAll)));
        WorldRepository repository = WorldSync.repository(cache, bus.publisher());

        Notifier notifier = new Notifier(kernel.messages(), kernel.messageSink());
        WorldsSettings settings = new WorldsSettings(ctx.config());
        WorldGeneratorResolver resolver = new WorldGeneratorResolver(
                settings.flatLayers(), settings.voidBiome(), settings.flatBiome(), kernel.log());
        BukkitWorldEngine engine = new BukkitWorldEngine(server, kernel.log(), resolver);
        InMemoryPendingDeletionRegistry pending = new InMemoryPendingDeletionRegistry();
        Clock clock = Clock.systemUTC();

        AtomicInteger inFlight = new AtomicInteger();
        Scheduler tracked = new InFlightScheduler(kernel.scheduler(), inFlight);

        GameRuleCatalog ruleCatalog = new BukkitGameRuleCatalog();
        WorldSettingApplier applier = new BukkitWorldSettingApplier(server, ruleCatalog, kernel.log());
        ApplyWorldSettingsOnLoad onLoad = new ApplyWorldSettingsOnLoad(repository, applier);

        WorldAccessPolicy policy = new WorldAccessPolicy(kernel.permissions(), engine);
        ForcedWorldEntryMarker forcedEntries = new ForcedWorldEntryMarker();
        BukkitWorldTeleporter teleporter = new BukkitWorldTeleporter(teleportEngine, forcedEntries);
        WorldHops worldHops = WorldHops.local(scope);
        if (ctx.config().getBoolean("cross-server.enabled", false)) {
            hops.register(new WorldHopResolver(
                    repository,
                    engine,
                    policy,
                    teleporter,
                    entryFee,
                    new BukkitSpawnSafety(),
                    kernel.permissions(),
                    kernel.events(),
                    notifier,
                    kernel.scheduler()));
            HopGate staffGate = (who, departure) -> teleportEngine
                    .gateHop(who, Destination.at(departure.destination()), TeleportKind.ADMIN)
                    .isOk();
            worldHops = new WorldHops(
                    Optional.of(hops.departures(new TeleportHopGate(teleportEngine))),
                    Optional.of(hops.departures(staffGate)),
                    scope);
        }
        WorldTeleportService worldTeleport = new WorldTeleportService(
                repository,
                engine,
                policy,
                teleporter,
                entryFee,
                kernel.permissions(),
                kernel.events(),
                notifier,
                tracked,
                kernel.playerLookup(),
                worldHops,
                kernel.log());
        WorldAccessListener accessListener = new WorldAccessListener(
                repository,
                policy,
                worldTeleport,
                engine,
                kernel.events(),
                kernel.scheduler(),
                notifier,
                forcedEntries,
                settings.redirectOnRestrictedJoin());
        ResolveVoidRescue voidRescue =
                new ResolveVoidRescue(repository, rescueTargets, kernel.worldLookup(), kernel.log(), clock);
        VoidRescueListener voidRescueListener = new VoidRescueListener(voidRescue, teleporter, kernel.permissions());
        ResolvePortalDestination resolvePortal = new ResolvePortalDestination(repository);
        WorldPortalListener portalListener = new WorldPortalListener(resolvePortal, server, server.getLogger());

        ChunkGenSource chunkGen = new BukkitChunkGenSource(server);
        WorldPregen pregen = new BukkitWorldPregen(
                chunkGen, kernel.scheduler(), engine, kernel.messages(), notifier, settings, kernel.log());
        PregenWorld pregenWorld = new PregenWorld(repository, engine, pregen, settings, notifier, tracked);

        WorldArchiver archiver = new WorldArchiver();
        InMemoryPendingRestoreRegistry pendingRestore = new InMemoryPendingRestoreRegistry();
        BukkitWorldArchive archive = new BukkitWorldArchive(
                server,
                kernel.scheduler(),
                engine,
                repository,
                archiver,
                worldTeleport,
                forcedEntries,
                settings,
                notifier,
                kernel.log(),
                dataFolder);
        BackupWorld backupWorld = new BackupWorld(repository, archive, notifier, tracked);
        ListBackups listBackups = new ListBackups(repository, archive);
        RestoreWorld restoreWorld = new RestoreWorld(repository, engine, archive, pendingRestore, notifier, tracked);

        WorldAutoUnloadSweep sweep = new WorldAutoUnloadSweep(
                kernel.scheduler(), engine, kernel.events(), settings, kernel.log(), Clock.systemUTC());
        AutoCloseable sweepHandle = sweep.start();
        WorldsPlaceholders worldsPlaceholders = new RepositoryWorldsPlaceholders(repository, engine);

        WorldListMenu[] listHolder = new WorldListMenu[1];
        BiConsumer<Player, PlayerRef> reopenList = (player, viewer) -> listHolder[0].open(player, viewer);
        WorldMainMenu mainMenu = new WorldMainMenu(menus, tracked, repository, engine, reopenList);
        WorldServerAdoption adoption = new WorldServerAdoption(
                persistence,
                tracked,
                kernel.log(),
                scope,
                networkEnabled,
                localName,
                engine,
                cache,
                bus.publisher(),
                settings::autoAdoptLoaded);
        boolean showRemote = worldHops.enabled();
        WorldsServices services = assemble(
                kernel,
                tracked,
                repository,
                notifier,
                engine,
                pending,
                settings,
                clock,
                ruleCatalog,
                worldTeleport,
                pregenWorld,
                backupWorld,
                listBackups,
                restoreWorld,
                reopenList,
                mainMenu::open,
                new ClaimWorld(adoption, notifier, tracked, kernel.log()),
                new SetWorldServer(
                        adoption, notifier, presence, tracked, kernel.log(), NetworkConfig.DEFAULT_SERVER_ID),
                scope,
                showRemote);
        WorldCreateMenu createMenu = new WorldCreateMenu(
                menus, tracked, services.createWorld(), settings::creationDefaults, notifier, textInput, reopenList);
        WorldGenerationMenu generationMenu = new WorldGenerationMenu(menus, tracked, repository);
        WorldGridMenu gridMenu = new WorldGridMenu(menus, tracked, repository, services.setWorldProperty());
        mainMenu.bind(
                gridMenu,
                generationMenu,
                (viewer, world) -> tracked.onGlobal(() -> {
                    if (engine.isLoaded(world)) {
                        services.unloadWorld().unload(viewer, world, true);
                    } else {
                        services.loadWorld().load(viewer, world);
                    }
                    org.bukkit.entity.Player live = server.getPlayer(viewer.uuid());
                    if (live != null) {
                        mainMenu.open(live, viewer, world);
                    }
                }));
        generationMenu.bind(mainMenu);
        gridMenu.bind(mainMenu);
        WorldListMenu worldListMenu = new WorldListMenu(
                menus,
                tracked,
                repository,
                engine,
                worldTeleport,
                mainMenu,
                createMenu,
                notifier,
                new WorldListMenu.Scope(scope, showRemote));
        listHolder[0] = worldListMenu;
        worldListMenu.register(menuBindings, dataFolder, kernel.log(), kernel.messages());
        mainMenu.register(menuBindings, dataFolder, kernel.log(), kernel.messages());
        createMenu.register(menuBindings, dataFolder, kernel.log());
        generationMenu.register(menuBindings, dataFolder, kernel.log(), kernel.messages());
        gridMenu.register(menuBindings, dataFolder, kernel.log(), kernel.messages());
        AtomicBoolean claimWent = new AtomicBoolean(true);
        ReconcileWorldsOnEnable reconcile = new ReconcileWorldsOnEnable(
                cache,
                engine,
                kernel.events(),
                clock,
                () -> settings.autoAdoptLoaded() && claimWent.get(),
                settings::autoLoadRegistered,
                () -> !networkEnabled || !scope.equals(NetworkWorld.UNSCOPED));

        Consumer<DomainEvent> applySubscriber = event -> {
            if (event instanceof WorldLoaded loaded) {
                kernel.scheduler().onGlobal(() -> onLoad.apply(loaded.name()));
            } else if (event instanceof WorldCreated created) {
                kernel.scheduler().onGlobal(() -> onLoad.apply(created.name()));
            } else if (event instanceof WorldSettingChanged changed) {
                kernel.scheduler().onGlobal(() -> onLoad.apply(changed.name()));
            }
        };
        events.subscribe(applySubscriber);

        List<Listener> listeners = List.of(
                new ForceGamemodeListener(repository, kernel.scheduler()),
                new AnimalSpawnListener(repository),
                accessListener,
                voidRescueListener,
                portalListener);
        List<CommandRegistration> commands = WorldCommands.all(services, kernel.messages());
        Runnable startReconcile = () -> adoption.claimThen(claimed -> {
            claimWent.set(claimed);
            reconcile.run();
            tracked.async(() -> {
                cache.reloadAll();
                WorldSync.announce(bus.publisher(), WorldChanged.SEVERAL);
            });
            services.refreshImportableFolders();
        });
        return new Wired(
                commands,
                listeners,
                startReconcile,
                () -> {
                    events.unsubscribe(applySubscriber);
                    closeQuietly(sweepHandle, kernel);
                    pregen.stopAll();
                    awaitDrain(inFlight);
                },
                resolver,
                worldsPlaceholders,
                reopenList,
                repository,
                engine,
                policy,
                WorldApiWrites.of(services));
    }

    private static void closeQuietly(AutoCloseable handle, KernelPorts kernel) {
        try {
            handle.close();
        } catch (Exception failure) {
            kernel.log().error("failed to stop the world auto-unload sweep", failure);
        }
    }

    private static void awaitDrain(AtomicInteger inFlight) {
        long deadline = System.nanoTime() + DRAIN_TIMEOUT.toNanos();
        while (inFlight.get() > 0 && System.nanoTime() < deadline) {
            Thread.onSpinWait();
        }
    }

    private static WorldsServices assemble(
            KernelPorts kernel,
            Scheduler scheduler,
            com.uxplima.uxmessentials.worlds.application.port.WorldRepository repository,
            Notifier notifier,
            BukkitWorldEngine engine,
            InMemoryPendingDeletionRegistry pending,
            WorldsSettings settings,
            Clock clock,
            GameRuleCatalog ruleCatalog,
            WorldTeleportService worldTeleport,
            PregenWorld pregenWorld,
            BackupWorld backupWorld,
            ListBackups listBackups,
            RestoreWorld restoreWorld,
            BiConsumer<Player, PlayerRef> openWorldList,
            com.uxplima.uxmessentials.worlds.adapter.inbound.gui.WorldMainOpener openWorldMain,
            ClaimWorld claimWorld,
            SetWorldServer setWorldServer,
            String scope,
            boolean showRemote) {
        CreateWorld createWorld = new CreateWorld(
                repository, engine, notifier, kernel.events(), scheduler, clock, settings::creationDefaults);
        ImportWorld importWorld = new ImportWorld(repository, engine, notifier, kernel.events(), scheduler, clock);
        LoadWorld loadWorld = new LoadWorld(repository, engine, notifier, kernel.events(), scheduler);
        UnloadWorld unloadWorld = new UnloadWorld(engine, notifier, kernel.events(), settings::protectDefaultWorld);
        UnregisterWorld unregisterWorld = new UnregisterWorld(repository, notifier, kernel.events(), scheduler);
        DeleteWorld deleteWorld = new DeleteWorld(
                repository,
                engine,
                pending,
                notifier,
                kernel.events(),
                scheduler,
                clock,
                settings::protectDefaultWorld,
                settings::deleteConfirmTimeout);
        ListWorlds listWorlds = new ListWorlds(repository, engine, scope, showRemote);
        WorldInfo worldInfo = new WorldInfo(repository);
        SetWorldProperty setProperty = new SetWorldProperty(repository, notifier, kernel.events(), scheduler);
        SetGamerule setGamerule = new SetGamerule(repository, ruleCatalog, notifier, kernel.events(), scheduler);
        SetWorldSpawn setSpawn = new SetWorldSpawn(repository, notifier, kernel.events(), scheduler);
        SetWorldAlias setAlias = new SetWorldAlias(repository, notifier, kernel.events(), scheduler);
        return new WorldsServices(
                createWorld,
                importWorld,
                loadWorld,
                unloadWorld,
                unregisterWorld,
                deleteWorld,
                listWorlds,
                worldInfo,
                setProperty,
                setGamerule,
                setSpawn,
                setAlias,
                pregenWorld,
                ruleCatalog,
                repository,
                kernel.scheduler(),
                engine::onDiskWorldNames,
                engine::worldNameOf,
                worldTeleport,
                backupWorld,
                listBackups,
                restoreWorld,
                openWorldList,
                openWorldMain,
                claimWorld,
                setWorldServer,
                scope,
                showRemote);
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            Runnable startReconcile,
            Runnable stop,
            WorldGeneratorResolver generatorResolver,
            WorldsPlaceholders worldsPlaceholders,
            BiConsumer<Player, PlayerRef> openWorldList,
            com.uxplima.uxmessentials.worlds.application.port.WorldRepository repository,
            com.uxplima.uxmessentials.worlds.application.port.WorldEngine engine,
            WorldAccessPolicy accessPolicy,
            WorldApiWrites apiWrites) {
        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(startReconcile, "startReconcile");
            Objects.requireNonNull(stop, "stop");
            Objects.requireNonNull(generatorResolver, "generatorResolver");
            Objects.requireNonNull(worldsPlaceholders, "worldsPlaceholders");
            Objects.requireNonNull(openWorldList, "openWorldList");
            Objects.requireNonNull(repository, "repository");
            Objects.requireNonNull(engine, "engine");
            Objects.requireNonNull(accessPolicy, "accessPolicy");
            Objects.requireNonNull(apiWrites, "apiWrites");
        }
    }
}
