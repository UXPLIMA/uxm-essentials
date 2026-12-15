package com.uxplima.uxmessentials.playerstate.adapter;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.playerstate.adapter.inbound.command.PlayerStateCommands;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.command.RegionBehaviourGate;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.gui.EnderseeView;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.gui.InvseeView;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.gui.MirrorEditing;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.gui.MirrorWindow;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.gui.OfflineContainerView;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.gui.PlaytimeView;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.listener.NoFlyWorldListener;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.listener.PlayerDataLoginListener;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.listener.PlayerStateListener;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.listener.PlaytimeImportListener;
import com.uxplima.uxmessentials.playerstate.adapter.inbound.listener.WorldCommandListener;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.BukkitInventoryViewer;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.BukkitNearbyPlayers;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.BukkitOnlineRoster;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.BukkitPlayerEffects;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.BukkitPlayerInfo;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.BukkitStateReconciler;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.InMemoryPlayerStateStore;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.MutablePlaytimeAfkStatus;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.OfflinePlayerStorage;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.PdcClearInventoryPreferences;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.PlaytimeSampler;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.VanillaPlaytime;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.nms.NmsItemCodec;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata.FileOfflinePlayerStorage;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata.PlayerDataFiles;
import com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata.PlayerPresence;
import com.uxplima.uxmessentials.playerstate.application.AdjustPlaytime;
import com.uxplima.uxmessentials.playerstate.application.Burn;
import com.uxplima.uxmessentials.playerstate.application.ClearInventory;
import com.uxplima.uxmessentials.playerstate.application.Extinguish;
import com.uxplima.uxmessentials.playerstate.application.Feed;
import com.uxplima.uxmessentials.playerstate.application.Freeze;
import com.uxplima.uxmessentials.playerstate.application.Heal;
import com.uxplima.uxmessentials.playerstate.application.ImportPlaytime;
import com.uxplima.uxmessentials.playerstate.application.ListNearby;
import com.uxplima.uxmessentials.playerstate.application.NoFlyWorldPolicy;
import com.uxplima.uxmessentials.playerstate.application.OpenContainer;
import com.uxplima.uxmessentials.playerstate.application.ResetPlaytime;
import com.uxplima.uxmessentials.playerstate.application.ResetRest;
import com.uxplima.uxmessentials.playerstate.application.SetAir;
import com.uxplima.uxmessentials.playerstate.application.SetExperience;
import com.uxplima.uxmessentials.playerstate.application.SetFoodLevel;
import com.uxplima.uxmessentials.playerstate.application.SetGamemode;
import com.uxplima.uxmessentials.playerstate.application.SetHealth;
import com.uxplima.uxmessentials.playerstate.application.SetPersonalTime;
import com.uxplima.uxmessentials.playerstate.application.SetPersonalWeather;
import com.uxplima.uxmessentials.playerstate.application.SetSpeed;
import com.uxplima.uxmessentials.playerstate.application.ShowPing;
import com.uxplima.uxmessentials.playerstate.application.ShowPlaytime;
import com.uxplima.uxmessentials.playerstate.application.ShowPosition;
import com.uxplima.uxmessentials.playerstate.application.Suicide;
import com.uxplima.uxmessentials.playerstate.application.ToggleClearInventoryConfirm;
import com.uxplima.uxmessentials.playerstate.application.ToggleFly;
import com.uxplima.uxmessentials.playerstate.application.ToggleGlow;
import com.uxplima.uxmessentials.playerstate.application.ToggleGod;
import com.uxplima.uxmessentials.playerstate.application.ToggleNightVision;
import com.uxplima.uxmessentials.playerstate.application.port.ClearInventoryPreferences;
import com.uxplima.uxmessentials.playerstate.application.port.InventoryViewer;
import com.uxplima.uxmessentials.playerstate.application.port.NearbyPlayers;
import com.uxplima.uxmessentials.playerstate.application.port.PlayerEffects;
import com.uxplima.uxmessentials.playerstate.application.port.PlayerInfo;
import com.uxplima.uxmessentials.playerstate.application.port.PlayerStateStore;
import com.uxplima.uxmessentials.playerstate.application.port.PlaytimeRepository;
import com.uxplima.uxmessentials.playerstate.application.port.StateReconciler;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.NetworkTargets;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.PlayerArgument;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiLayouts;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.inbound.gui.HubTrail;
import com.uxplima.uxmessentials.shared.adapter.outbound.team.PlayerTeamCoordinator;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmlib.menu.Menus;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class PlayerstateWiring {

    private PlayerstateWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            PlaytimeRepository playtimeRepository,
            GuiLayouts guiLayouts,
            Menus menus,
            HubTrail hubTrail,
            MirrorWindow mirrorWindow,
            PlayerTeamCoordinator teams,
            RegionBehaviourGate regions,
            NetworkPresence presence,
            PlayerArgument.Visibility visibility) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(playtimeRepository, "playtimeRepository");
        Objects.requireNonNull(guiLayouts, "guiLayouts");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(hubTrail, "hubTrail");
        Objects.requireNonNull(mirrorWindow, "mirrorWindow");
        Objects.requireNonNull(teams, "teams");
        Objects.requireNonNull(regions, "regions");
        Objects.requireNonNull(presence, "presence");
        Objects.requireNonNull(visibility, "visibility");
        KernelPorts kernel = ctx.kernel();
        ConfigStore config = ctx.config();
        Clock clock = Clock.systemUTC();

        PlayerStateStore store = new InMemoryPlayerStateStore();
        StateReconciler reconciler = new BukkitStateReconciler(kernel.scheduler());
        PlayerEffects effects = new BukkitPlayerEffects(kernel.scheduler(), teams);
        Notifier notifier = new Notifier(kernel.messages(), kernel.messageSink());
        PlayerDataFiles playerData = playerDataFiles(kernel.log());
        OfflinePlayerStorage offlineStorage =
                playerData == null ? OfflinePlayerStorage.unavailable() : offlineStorage(playerData, kernel.log());
        MirrorEditing mirrors =
                new MirrorEditing(kernel.scheduler(), mirrorWindow, offlineStorage, notifier, kernel.log());
        InventoryViewer inventoryViewer = new BukkitInventoryViewer(
                new InvseeView(mirrors), new EnderseeView(mirrors), new OfflineContainerView(mirrors));
        NearbyPlayers nearby = new BukkitNearbyPlayers(kernel.scheduler());
        PlayerInfo info = new BukkitPlayerInfo();
        ClearInventoryPreferences clearPrefs = new PdcClearInventoryPreferences();

        NetworkTargets targets = new NetworkTargets(
                kernel.playerLookup(),
                kernel.scheduler(),
                presence,
                visibility,
                new CommandFeedback(kernel.messages()));
        Ports ports = new Ports(
                store,
                reconciler,
                effects,
                inventoryViewer,
                nearby,
                info,
                notifier,
                clearPrefs,
                playtimeRepository,
                targets);
        PlayerStateServices services = assemble(kernel, config, clock, ports);
        PlayerstateSettings settings = new PlayerstateSettings(config);
        NoFlyWorldPolicy noFlyWorlds = new NoFlyWorldPolicy(settings.noFlyWorlds());
        MutablePlaytimeAfkStatus afkStatus = new MutablePlaytimeAfkStatus();
        PlaytimeSampler sampler = new PlaytimeSampler(
                kernel.scheduler(),
                playtimeRepository,
                afkStatus,
                new BukkitOnlineRoster(plugin),
                clock,
                settings.playtimeTracking(),
                Duration.ofSeconds(settings.playtimeSampleSeconds()));
        PlaytimeView playtimeView = new PlaytimeView(
                new GuiText(kernel.messages()),
                kernel.scheduler(),
                guiLayouts,
                kernel.messages(),
                services.showPlaytime(),
                menus,
                hubTrail);
        PlaytimeAdmin playtimeAdmin = new PlaytimeAdmin(
                kernel.scheduler(),
                new AdjustPlaytime(playtimeRepository, notifier, clock),
                new ImportPlaytime(playtimeRepository, notifier, clock),
                new VanillaPlaytime(kernel.scheduler()),
                kernel.log());
        List<CommandRegistration> commands = PlayerStateCommands.all(
                services, kernel.messages(), noFlyWorlds, playtimeView, playtimeAdmin, store, regions);
        List<Listener> listeners = new ArrayList<>(List.of(
                new PlayerStateListener(store, reconciler, teams),
                new WorldCommandListener(settings.worldCommandPolicy(), kernel.messages(), kernel.messageSink()),
                new NoFlyWorldListener(noFlyWorlds, kernel.scheduler(), kernel.messages(), kernel.messageSink()),
                mirrors));
        if (settings.playtimeImportOnJoin()) {
            listeners.add(new PlaytimeImportListener(playtimeAdmin));
        }
        if (playerData != null) {
            PlayerDataLoginListener logins =
                    new PlayerDataLoginListener(playerData, PlayerPresence.shared(), kernel.messages(), kernel.log());
            logins.adoptOnline(plugin.getServer().getOnlinePlayers());
            listeners.add(logins);
        }
        return new Wired(
                commands,
                List.copyOf(listeners),
                mirrors,
                services,
                store,
                info,
                sampler,
                afkStatus,
                playtimeView,
                offlineStorage);
    }

    private static @Nullable PlayerDataFiles playerDataFiles(Logger log) {
        try {
            return new PlayerDataFiles(NmsItemCodec.playerDataDirectory(), PlayerPresence.shared());
        } catch (LinkageError | RuntimeException moved) {
            log.warn(
                    "event=offline_inventories_unavailable reason={}; offline /invsee and /endersee are off",
                    String.valueOf(moved));
            return null;
        }
    }

    private static OfflinePlayerStorage offlineStorage(PlayerDataFiles files, Logger log) {
        try {
            return new FileOfflinePlayerStorage(files, NmsItemCodec.ofServer(), log);
        } catch (LinkageError | RuntimeException moved) {
            log.warn(
                    "event=offline_inventories_unavailable reason={}; offline /invsee and /endersee are off",
                    String.valueOf(moved));
            return OfflinePlayerStorage.unavailable();
        }
    }

    private static PlayerStateServices assemble(KernelPorts kernel, ConfigStore config, Clock clock, Ports ports) {
        boolean healRemovesEffects = config.getBoolean("heal-remove-effects", false);
        boolean restEnabled = config.getBoolean("rest-enabled", true);
        var events = kernel.events();
        PlayerStateStore store = ports.store();
        StateReconciler reconciler = ports.reconciler();
        PlayerEffects effects = ports.effects();
        InventoryViewer inventoryViewer = ports.inventoryViewer();
        Notifier notifier = ports.notifier();
        return new PlayerStateServices(
                new ToggleGod(store, reconciler, notifier, events, clock),
                new ToggleFly(store, reconciler, notifier, events, clock),
                new Heal(effects, notifier, events, clock, healRemovesEffects),
                new Feed(effects, notifier, events, clock),
                new SetFoodLevel(effects, notifier),
                new SetHealth(effects, notifier),
                new SetGamemode(store, reconciler, notifier, events, clock),
                new SetSpeed(store, reconciler, notifier, events, clock),
                new Extinguish(effects, notifier),
                new ClearInventory(effects, notifier, ports.clearPreferences(), clock),
                new ToggleClearInventoryConfirm(ports.clearPreferences(), notifier),
                new OpenContainer(inventoryViewer, notifier),
                new Suicide(effects, notifier),
                new ListNearby(ports.nearby(), notifier),
                new ToggleNightVision(effects, notifier),
                new ToggleGlow(effects, notifier),
                new SetPersonalTime(effects, notifier),
                new SetPersonalWeather(effects, notifier),
                new SetExperience(effects, notifier),
                new SetAir(effects, notifier),
                new Burn(effects, notifier),
                new Freeze(effects, notifier),
                new ShowPosition(ports.info(), notifier),
                new ShowPing(ports.info(), notifier),
                new ShowPlaytime(ports.playtimeRepository(), ports.info(), notifier, clock),
                new ResetPlaytime(ports.playtimeRepository(), notifier),
                new ResetRest(effects, notifier, restEnabled),
                kernel.playerLookup(),
                ports.targets());
    }

    private record Ports(
            PlayerStateStore store,
            StateReconciler reconciler,
            PlayerEffects effects,
            InventoryViewer inventoryViewer,
            NearbyPlayers nearby,
            PlayerInfo info,
            Notifier notifier,
            ClearInventoryPreferences clearPreferences,
            PlaytimeRepository playtimeRepository,
            NetworkTargets targets) {}

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            MirrorEditing mirrors,
            PlayerStateServices services,
            PlayerStateStore store,
            PlayerInfo info,
            PlaytimeSampler sampler,
            MutablePlaytimeAfkStatus afkStatus,
            PlaytimeView playtimeView,
            OfflinePlayerStorage offlineStorage) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(mirrors, "mirrors");
            Objects.requireNonNull(services, "services");
            Objects.requireNonNull(store, "store");
            Objects.requireNonNull(info, "info");
            Objects.requireNonNull(sampler, "sampler");
            Objects.requireNonNull(afkStatus, "afkStatus");
            Objects.requireNonNull(playtimeView, "playtimeView");
            Objects.requireNonNull(offlineStorage, "offlineStorage");
        }

        public void startBackgroundWork() {
            sampler.start();
        }

        public void stop() {
            sampler.stop();
            mirrors.stop();
        }
    }
}
