package com.uxplima.uxmessentials.vanish.adapter;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

import org.bukkit.Server;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.persistence.vanish.VanishRecordStores;
import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandRegistration;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.Bus;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.module.KernelPorts;
import com.uxplima.uxmessentials.shared.application.module.ModuleContext;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.vanish.adapter.inbound.command.VanishCommand;
import com.uxplima.uxmessentials.vanish.adapter.inbound.listener.VanishLifecycleListener;
import com.uxplima.uxmessentials.vanish.adapter.inbound.listener.VanishLoginListener;
import com.uxplima.uxmessentials.vanish.adapter.inbound.listener.VanishProtectionListener;
import com.uxplima.uxmessentials.vanish.adapter.inbound.listener.VanishSilentContainerListener;
import com.uxplima.uxmessentials.vanish.adapter.outbound.BukkitVanishBuffs;
import com.uxplima.uxmessentials.vanish.adapter.outbound.BukkitVanishLevelResolver;
import com.uxplima.uxmessentials.vanish.adapter.outbound.BukkitVanishView;
import com.uxplima.uxmessentials.vanish.adapter.outbound.BusVanishBus;
import com.uxplima.uxmessentials.vanish.adapter.outbound.ForeignVanishStore;
import com.uxplima.uxmessentials.vanish.adapter.outbound.InMemoryVanishStore;
import com.uxplima.uxmessentials.vanish.adapter.outbound.PdcVanishPickup;
import com.uxplima.uxmessentials.vanish.adapter.outbound.VanishActionBar;
import com.uxplima.uxmessentials.vanish.adapter.outbound.VanishConnectionMessenger;
import com.uxplima.uxmessentials.vanish.application.ApplyVanishOnJoin;
import com.uxplima.uxmessentials.vanish.application.DepartVanished;
import com.uxplima.uxmessentials.vanish.application.JoinVanishReconciler;
import com.uxplima.uxmessentials.vanish.application.ListVanished;
import com.uxplima.uxmessentials.vanish.application.NetworkVanishRoster;
import com.uxplima.uxmessentials.vanish.application.RememberVanish;
import com.uxplima.uxmessentials.vanish.application.SetVanishLevel;
import com.uxplima.uxmessentials.vanish.application.ToggleVanish;
import com.uxplima.uxmessentials.vanish.application.VanishConfig;
import com.uxplima.uxmessentials.vanish.application.VanishNetworkSync;
import com.uxplima.uxmessentials.vanish.application.port.NetworkVanishStore;
import com.uxplima.uxmessentials.vanish.application.port.VanishBuffs;
import com.uxplima.uxmessentials.vanish.application.port.VanishBus;
import com.uxplima.uxmessentials.vanish.application.port.VanishLevelResolver;
import com.uxplima.uxmessentials.vanish.application.port.VanishPickupPreferences;
import com.uxplima.uxmessentials.vanish.application.port.VanishStore;
import com.uxplima.uxmessentials.vanish.application.port.VanishView;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VanishWiring {

    private static final Duration ACTION_BAR_REFRESH = Duration.ofSeconds(1);

    private static final int MAX_SERVER_NAME = 255;

    private static final Duration FOREIGN_VANISH_POLL = Duration.ofMillis(250);

    private VanishWiring() {}

    public static Wired wire(
            Plugin plugin,
            ModuleContext ctx,
            Persistence persistence,
            Bus bus,
            NetworkPresence presence,
            Consumer<UUID> vanishChanged,
            BedrockDetector bedrock) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(ctx, "ctx");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(presence, "presence");
        KernelPorts kernel = ctx.kernel();
        VanishConfig config = VanishConfig.from(ctx.config(), kernel.log());

        Objects.requireNonNull(vanishChanged, "vanishChanged");
        InMemoryVanishStore store = new InMemoryVanishStore(vanishChanged);
        BukkitVanishLevelResolver levels = new BukkitVanishLevelResolver();
        BukkitVanishView view = new BukkitVanishView(plugin, kernel.scheduler(), levels);
        Notifier notifier = new Notifier(kernel.messages(), kernel.messageSink());
        VanishBuffs buffs = new BukkitVanishBuffs(
                plugin.getServer(), kernel.scheduler(), config.nightVision(), config.allowFlight());
        VanishPickupPreferences pickup = new PdcVanishPickup(plugin.getServer(), config.pickupItems());

        if (presence.localServer().length() > MAX_SERVER_NAME) {
            kernel.log()
                    .warn(
                            "network.server-name in config.conf is longer than {} characters, so vanish cannot record"
                                    + " which backend a vanished player is on and a server switch shows them."
                                    + " Shorten it.",
                            MAX_SERVER_NAME);
        }
        RememberVanish remember = new RememberVanish(
                VanishRecordStores.jooq(persistence),
                presence.localServer(),
                kernel.scheduler(),
                Clock.systemUTC(),
                kernel.log());
        CrossServer cross = crossServer(config, bus, presence, store, view, kernel);
        NetworkVanishStore network = cross.network();
        ToggleVanish toggleVanish =
                new ToggleVanish(store, view, levels, notifier, buffs, cross.bus(), kernel.events(), remember);
        SetVanishLevel setVanishLevel = new SetVanishLevel(store, view, levels, buffs, cross.bus(), remember);
        ListVanished listVanished = new ListVanished(store, levels, network);
        JoinVanishReconciler reconciler = new JoinVanishReconciler(network, store);
        ApplyVanishOnJoin applyOnJoin = new ApplyVanishOnJoin(
                reconciler,
                toggleVanish,
                setVanishLevel,
                remember,
                store,
                view,
                levels,
                cross.bus(),
                presence,
                Clock.systemUTC(),
                config.hopWindow());
        DepartVanished departVanished = new DepartVanished(store, cross.bus(), remember);
        VanishLoginListener login =
                new VanishLoginListener(remember, kernel.scheduler(), kernel.log(), config.loadTimeout());
        Function<UUID, Optional<String>> networkName = network::nameOf;
        VanishConnectionMessenger messenger =
                new VanishConnectionMessenger(kernel.scheduler(), kernel.messages(), levels, config, bedrock);
        VanishActionBar actionBar =
                new VanishActionBar(plugin.getServer(), kernel.scheduler(), kernel.messages(), store, config);

        List<CommandRegistration> commands = List.of(new VanishCommand(
                toggleVanish,
                listVanished,
                pickup,
                messenger,
                actionBar,
                plugin.getServer(),
                kernel.messages(),
                networkName));
        List<Listener> listeners = List.of(
                login,
                new VanishLifecycleListener(
                        store,
                        view,
                        applyOnJoin,
                        departVanished,
                        remember,
                        login,
                        kernel.scheduler(),
                        kernel.log(),
                        config,
                        plugin.getServer()),
                new VanishProtectionListener(store, config, pickup),
                new VanishSilentContainerListener(
                        store, kernel.scheduler(), plugin.getServer(), config.silentChests()));
        @Nullable AutoCloseable actionBarTask = config.actionBar()
                ? kernel.scheduler().repeatGlobal(actionBar::refresh, ACTION_BAR_REFRESH, ACTION_BAR_REFRESH)
                : null;
        Foreign foreign = foreign(config, store, plugin.getServer(), kernel);
        remember.releaseOrphans();
        Duration sighting = config.hopWindow().dividedBy(3);
        AutoCloseable sightingTask =
                kernel.scheduler().repeatGlobal(() -> remember.refresh(store.vanished()), sighting, sighting);
        return new Wired(
                commands,
                listeners,
                store,
                foreign.store(),
                toggleVanish,
                levels,
                network,
                login,
                remember,
                sightingTask,
                actionBarTask,
                foreign.poll());
    }

    private static Foreign foreign(VanishConfig config, VanishStore store, Server server, KernelPorts kernel) {
        if (!config.readForeignVanish() || !ForeignVanishStore.present(server)) {
            return new Foreign(store, null);
        }
        Logger log = kernel.log();
        ForeignVanishStore.ForeignVanishPoll poll = new ForeignVanishStore.ForeignVanishPoll(server, log);
        log.info("event=foreign_vanish_bound level={}", config.foreignVanishLevel());
        return new Foreign(
                new ForeignVanishStore(store, poll, VanishLevel.of(config.foreignVanishLevel())),
                kernel.scheduler().repeatGlobal(poll::refresh, FOREIGN_VANISH_POLL, FOREIGN_VANISH_POLL));
    }

    private record Foreign(VanishStore store, @Nullable AutoCloseable poll) {}

    private static CrossServer crossServer(
            VanishConfig config,
            Bus bus,
            NetworkPresence presence,
            VanishStore store,
            VanishView view,
            KernelPorts kernel) {
        if (!config.crossServer()) {
            return new CrossServer(VanishBus.disabled(), NetworkVanishStore.empty());
        }
        NetworkVanishRoster network = new NetworkVanishRoster(presence, Clock.systemUTC(), config.hopWindow());
        BusVanishBus vanishBus = new BusVanishBus(bus.publisher(), bus.bootNonce(), true);
        vanishBus.subscribe(
                new VanishNetworkSync(network, store, view, vanishBus, kernel.playerLookup(), kernel.scheduler()));
        bus.registry().register(vanishBus::onFrame);
        return new CrossServer(vanishBus, network);
    }

    private record CrossServer(VanishBus bus, NetworkVanishStore network) {}

    public record Wired(
            List<CommandRegistration> commands,
            List<Listener> listeners,
            InMemoryVanishStore store,
            VanishStore shared,
            ToggleVanish toggleVanish,
            VanishLevelResolver levels,
            NetworkVanishStore network,
            VanishLoginListener login,
            RememberVanish remember,
            AutoCloseable sightingTask,
            @Nullable AutoCloseable actionBarTask,
            @Nullable AutoCloseable foreignVanishPoll) {

        public Wired {
            commands = List.copyOf(commands);
            listeners = List.copyOf(listeners);
            Objects.requireNonNull(store, "store");
            Objects.requireNonNull(shared, "shared");
            Objects.requireNonNull(toggleVanish, "toggleVanish");
            Objects.requireNonNull(levels, "levels");
            Objects.requireNonNull(network, "network");
            Objects.requireNonNull(login, "login");
            Objects.requireNonNull(remember, "remember");
            Objects.requireNonNull(sightingTask, "sightingTask");
        }

        public VanishStore vanishStore() {
            return shared;
        }

        public void stop() {
            cancel(sightingTask, "sighting");
            remember.releaseAllNow();
            store.clear();
            network.clear();
            login.clear();
            cancel(actionBarTask, "action-bar");
            cancel(foreignVanishPoll, "foreign-vanish poll");
        }

        private static void cancel(@Nullable AutoCloseable task, String what) {
            if (task == null) {
                return;
            }
            try {
                task.close();
            } catch (Exception cancelFailed) {
                throw new IllegalStateException("failed to cancel the vanish " + what + " task", cancelFailed);
            }
        }
    }
}
