package com.uxplima.uxmessentials.warps.adapter;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.persistence.warps.CachedWarpRepository;
import com.uxplima.uxmessentials.persistence.warps.WarpRepositories;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.ListDisplayMode;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.NetworkConfig;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.WarpSync;
import com.uxplima.uxmessentials.shared.adapter.outbound.hop.CrossServerHops;
import com.uxplima.uxmessentials.shared.application.PasswordAttempts;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.teleport.PaidTeleports;
import com.uxplima.uxmessentials.shared.domain.WorldBlacklist;
import com.uxplima.uxmessentials.shared.network.WarpChanged;
import com.uxplima.uxmessentials.teleport.application.TeleportEngine;
import com.uxplima.uxmessentials.teleport.application.TeleportHopGate;
import com.uxplima.uxmessentials.warps.adapter.inbound.command.WarpCommands;
import com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpBrowseMenu;
import com.uxplima.uxmessentials.warps.adapter.outbound.TeleportWarpAdapter;
import com.uxplima.uxmessentials.warps.adapter.outbound.WarpServerAdoption;
import com.uxplima.uxmessentials.warps.application.DelWarp;
import com.uxplima.uxmessentials.warps.application.ListWarps;
import com.uxplima.uxmessentials.warps.application.MoveWarp;
import com.uxplima.uxmessentials.warps.application.SetWarp;
import com.uxplima.uxmessentials.warps.application.SetWarpServer;
import com.uxplima.uxmessentials.warps.application.UseWarp;
import com.uxplima.uxmessentials.warps.application.WarpAccess;
import com.uxplima.uxmessentials.warps.application.WarpHopResolver;
import com.uxplima.uxmessentials.warps.application.WarpHops;
import com.uxplima.uxmessentials.warps.application.WarpInfo;
import com.uxplima.uxmessentials.warps.application.port.WarpEconomy;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.application.port.WarpTeleporter;
import com.uxplima.uxmlib.gui.input.TextInput;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WarpsWiring {

    private WarpsWiring() {}

    public static Wired wire(
            ModuleContext ctx,
            Persistence persistence,
            TeleportEngine teleportEngine,
            PaidTeleports paid,
            Optional<WarpEconomy> economy,
            Bus bus,
            CrossServerHops hops,
            Optional<String> recordedServer,
            NetworkPresence presence,
            GuiLayouts guiLayouts,
            TextInput textInput,
            com.uxplima.uxmlib.menu.Menus menus,
            com.uxplima.uxmlib.menu.binding.MenuBindings menuBindings) {
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(teleportEngine, "teleportEngine");
        Objects.requireNonNull(paid, "paid");
        Objects.requireNonNull(economy, "economy");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(hops, "hops");
        Objects.requireNonNull(recordedServer, "recordedServer");
        Objects.requireNonNull(presence, "presence");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(textInput, "textInput");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(menuBindings, "menuBindings");
        KernelPorts kernel = ctx.kernel();
        CachedWarpRepository cached = WarpRepositories.cachedConcrete(
                persistence,
                com.uxplima.uxmessentials.shared.adapter.outbound.lookup.PlayerNames.resolver(kernel.playerLookup()));
        var categoryRepository = WarpRepositories.categoriesConcrete(persistence);
        bus.registry().register(WarpSync.listener(cached, kernel.scheduler()));
        bus.registry().register(message -> {
            if (message instanceof com.uxplima.uxmessentials.shared.network.WarpChanged) {
                kernel.scheduler().async(() -> categoryRepository.reloadAll());
            }
        });
        cached.all();
        bus.registry().registerResync(() -> {
            cached.reloadAll();
            categoryRepository.reloadAll();
        });
        WarpRepository repository = WarpSync.repository(cached, bus.publisher());

        Notifier notifier = new Notifier(kernel.messages(), kernel.messageSink());
        WarpTeleportRegistry teleportRegistry = new WarpTeleportRegistry();
        WarpTeleporter teleporter = new TeleportWarpAdapter(teleportEngine, teleportRegistry, kernel.scheduler());
        var playerWarpHandle = new com.uxplima.uxmessentials.warps.adapter.inbound.gui.PlayerWarpRepositoryHandle();
        var playerWarpGoTo = new com.uxplima.uxmessentials.warps.adapter.inbound.gui.PlayerWarpGoToHandle();
        String localServer = hops.server();
        WarpHops warpHops = WarpHops.local(localServer);
        if (ctx.config().getBoolean("cross-server.enabled", false)) {
            hops.register(new WarpHopResolver(
                    repository,
                    teleporter,
                    economy,
                    new com.uxplima.uxmessentials.warps.adapter.outbound.BukkitWarpSafetyChecker(),
                    kernel.permissions(),
                    notifier,
                    kernel.scheduler(),
                    localServer));
            warpHops = new WarpHops(Optional.of(hops.departures(new TeleportHopGate(teleportEngine))), localServer);
        }
        UseWarp useWarp = new UseWarp(
                repository,
                new WarpAccess(kernel.permissions(), economy),
                teleporter,
                notifier,
                new com.uxplima.uxmessentials.warps.adapter.outbound.BukkitWarpSafetyChecker(),
                kernel.permissions(),
                kernel.scheduler(),
                kernel.playerLookup(),
                warpHops,
                paid,
                PasswordAttempts.fromConfig(ctx.config(), java.time.Clock.systemUTC()),
                kernel.log());
        var editorView = new com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpEditorView(
                menus,
                kernel.messages(),
                kernel.scheduler(),
                repository,
                textInput,
                useWarp,
                playerWarpHandle,
                playerWarpGoTo);
        var presets = com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpPresets.read(
                ctx.config(),
                com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpPresets.bundled(kernel.log()),
                kernel.log());
        var soundSelectorView = com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpSoundSelectorView.create(
                kernel.messages(), menus, editorView, textInput, presets);
        var soundMenu = com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpSoundMenu.create(
                menus, soundSelectorView, editorView, textInput);
        soundMenu.register(menuBindings, guiLayouts.dataFolder(), kernel.log());
        var particleSelectorView = com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpParticleSelectorView.create(
                kernel.messages(), menus, editorView, textInput, presets);
        var welcomeMessagesView = com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpWelcomeMessagesView.create(
                menus, kernel.scheduler(), textInput, repository, editorView);
        welcomeMessagesView.register(menuBindings, guiLayouts.dataFolder(), kernel.log());
        categoryRepository.all();
        var categoryManagerView = new com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpCategoryManagerMenu(
                menus, kernel.messages(), kernel.scheduler(), categoryRepository, textInput);
        categoryManagerView.register(menuBindings, guiLayouts.dataFolder(), kernel.log());
        var categorySettingsView = new com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpCategorySettingsView(
                menus,
                kernel.messages(),
                textInput,
                new com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpCategoryEdits(
                        categoryRepository, kernel.scheduler()),
                (player, viewer) -> categoryManagerView.open(player, viewer));
        categorySettingsView.register(menuBindings, guiLayouts.dataFolder(), kernel.log());
        var categorySelectorView = new com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpCategorySelectorMenu(
                menus, kernel.messages(), kernel.scheduler(), categoryRepository, editorView);
        categorySelectorView.register(menuBindings, guiLayouts.dataFolder(), kernel.log());
        editorView.bind(categorySelectorView, welcomeMessagesView, soundMenu, soundSelectorView, particleSelectorView);
        editorView.register(menuBindings, guiLayouts.dataFolder(), kernel.log());
        var categoryParentSelectorView =
                new com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpCategoryParentSelectorMenu(
                        menus, kernel.messages(), kernel.scheduler(), categoryRepository, categorySettingsView);
        categoryParentSelectorView.register(menuBindings, guiLayouts.dataFolder(), kernel.log());
        categorySettingsView.bind(categoryParentSelectorView);
        SetWarp setWarp = new SetWarp(
                repository,
                notifier,
                kernel.events(),
                kernel.gate(),
                Clock.systemUTC(),
                worldBlacklist(ctx.config()),
                recordedServer);
        var createPrompt = new com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpCreatePrompt(
                kernel.messages(), textInput, setWarp, editorView);
        var managerHolder = new com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpManagerMenu[1];
        var managerView = new com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpManagerMenu(
                menus,
                kernel.scheduler(),
                repository,
                kernel.messages(),
                editorView,
                categoryManagerView,
                createPrompt.boundTo((player, viewer) -> managerHolder[0].open(player, viewer)));
        managerHolder[0] = managerView;
        managerView.register(menuBindings, guiLayouts.dataFolder(), kernel.log());
        categoryManagerView.bind(categorySettingsView, (player, viewer) -> managerView.open(player, viewer));
        var browseMenu = new WarpBrowseMenu(menus, kernel.scheduler(), useWarp, kernel.messages(), categoryRepository);
        browseMenu.register(menuBindings, guiLayouts.dataFolder(), kernel.log());

        SetWarpServer setWarpServer = new SetWarpServer(
                cached,
                notifier,
                presence,
                () -> bus.publisher().publish(new WarpChanged(localServer, "*")),
                kernel.log(),
                recordedServer,
                NetworkConfig.DEFAULT_SERVER_ID);
        WarpServices services = assemble(
                kernel,
                repository,
                notifier,
                browseMenu,
                editorView,
                ctx,
                useWarp,
                managerView,
                setWarpServer,
                recordedServer);
        var commands = WarpCommands.all(services, kernel.messages(), () -> ListDisplayMode.from(ctx.config()));
        var listeners = List.<org.bukkit.event.Listener>of(
                new com.uxplima.uxmessentials.warps.adapter.inbound.listener.WarpArrivalNotificationListener(
                        kernel.scheduler(), ctx.config(), teleportRegistry),
                new com.uxplima.uxmessentials.warps.adapter.inbound.listener.WarpSignListener(
                        repository, services.useWarp(), kernel.permissions(), ctx.config(), kernel.messages()));
        return new Wired(
                commands,
                listeners,
                repository,
                services.listWarps(),
                services.warpMenu(),
                editorView,
                playerWarpHandle,
                playerWarpGoTo,
                teleportRegistry,
                teleportRegistry::clear,
                services.setWarp(),
                services.moveWarp(),
                services.delWarp(),
                new WarpServerAdoption(persistence, kernel, recordedServer, cached, bus.publisher()),
                cached);
    }

    public static WorldBlacklist worldBlacklist(ConfigStore warpsConfig) {
        return WorldBlacklist.of(warpsConfig.getStringList("world-blacklist", List.of()));
    }

    private static WarpServices assemble(
            KernelPorts kernel,
            WarpRepository repository,
            Notifier notifier,
            WarpBrowseMenu browseMenu,
            com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpEditorView editorView,
            com.uxplima.uxmessentials.shared.application.module.ModuleContext ctx,
            UseWarp useWarp,
            com.uxplima.uxmessentials.warps.adapter.inbound.gui.WarpManagerMenu managerView,
            SetWarpServer setWarpServer,
            Optional<String> recordedServer) {
        Clock clock = Clock.systemUTC();
        WorldBlacklist worldBlacklist = worldBlacklist(ctx.config());
        return new WarpServices(
                useWarp,
                new SetWarp(
                        repository, notifier, kernel.events(), kernel.gate(), clock, worldBlacklist, recordedServer),
                new DelWarp(repository, notifier, kernel.events(), kernel.gate()),
                new ListWarps(repository, kernel.permissions(), notifier),
                new WarpInfo(repository, notifier),
                new MoveWarp(repository, notifier, kernel.events(), worldBlacklist, recordedServer),
                browseMenu,
                kernel.playerLookup(),
                repository,
                editorView,
                managerView,
                kernel.scheduler(),
                setWarpServer);
    }

    public record Wired(
            List<CommandRegistration> commands,
            List<org.bukkit.event.Listener> listeners,
            WarpRepository repository,
            ListWarps listWarps,
            WarpBrowseMenu warpMenu,
            com.uxplima.uxmessentials.warps.adapter.inbound.gui.@org.jspecify.annotations.Nullable WarpEditorView
                    editorView,
            com.uxplima.uxmessentials.warps.adapter.inbound.gui.PlayerWarpRepositoryHandle playerWarpHandle,
            com.uxplima.uxmessentials.warps.adapter.inbound.gui.PlayerWarpGoToHandle playerWarpGoTo,
            WarpTeleportRegistry teleportRegistry,
            Runnable stopAction,
            SetWarp setWarp,
            MoveWarp moveWarp,
            DelWarp delWarp,
            Runnable serverAdoption,
            CachedWarpRepository cache) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(repository, "repository");
            Objects.requireNonNull(listWarps, "listWarps");
            Objects.requireNonNull(warpMenu, "warpMenu");
            Objects.requireNonNull(playerWarpHandle, "playerWarpHandle");
            Objects.requireNonNull(playerWarpGoTo, "playerWarpGoTo");
            Objects.requireNonNull(setWarp, "setWarp");
            Objects.requireNonNull(moveWarp, "moveWarp");
            Objects.requireNonNull(delWarp, "delWarp");
            Objects.requireNonNull(teleportRegistry, "teleportRegistry");
            Objects.requireNonNull(stopAction, "stopAction");
            Objects.requireNonNull(serverAdoption, "serverAdoption");
        }

        public void stop() {
            stopAction.run();
        }
    }
}
