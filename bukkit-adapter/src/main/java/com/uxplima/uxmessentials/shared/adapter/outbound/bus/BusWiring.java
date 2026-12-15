package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.security.SecureRandom;
import java.util.Objects;

import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.network.BusTransport;
import com.uxplima.uxmessentials.shared.network.ServerPing;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BusWiring {

    private BusWiring() {}

    public static Wired wire(Plugin plugin, ConfigStore config, Scheduler scheduler, Logger log) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(log, "log");
        NetworkConfig network = NetworkConfig.from(config);
        if (!network.enabled()) {
            log.info("network sync disabled (network.enabled = false in config.conf); bus runs local-only");
            return new Wired(Bus.disabled(network.serverId()), null, null, null, network, Carriers.NONE, scheduler);
        }
        if (NetworkConfig.isDefaultServerName(network.serverId())) {
            log.warn(
                    "network.server-name in config.conf is still the default '{}' while network.enabled is true."
                            + " Give every backend its own name (for example server-name = \"survival-1\"): two"
                            + " backends left on the same name drop each other's sync frames.",
                    network.serverId());
        }
        network.busSecretProblem().ifPresent(problem -> log.warn("{}", problem));
        RemoteSyncRegistry registry = new RemoteSyncRegistry();
        Carriers carriers = selectTransport(plugin, network, scheduler, registry.receipts(), log);
        BusTransport transport = carriers.transport();
        long bootNonce = bootNonce();
        DuplicateServerNames duplicates = new DuplicateServerNames(
                network.serverId(), bootNonce, network.peerLivenessWindow(), System::currentTimeMillis, log);
        BusCore core = new BusCore(transport, network.serverId(), registry, duplicates, log);
        ClusterPeers peers = new ClusterPeers(network.peerLivenessWindow());
        registry.register(peers.listener());
        ClusterHeartbeat heartbeat = new ClusterHeartbeat(core, scheduler, network.heartbeatInterval(), bootNonce, log);
        return new Wired(
                new Bus(core, registry, bootNonce),
                new Lifecycle(core, heartbeat, log, network),
                peers,
                duplicates,
                network,
                carriers,
                scheduler);
    }

    private static long bootNonce() {
        SecureRandom random = new SecureRandom();
        long nonce;
        do {
            nonce = random.nextLong();
        } while (nonce == ServerPing.NO_NONCE);
        return nonce;
    }

    private static Carriers selectTransport(
            Plugin plugin, NetworkConfig network, Scheduler scheduler, CarrierReceipts receipts, Logger log) {
        if (!network.transportRecognized()) {
            log.warn(
                    "unknown network.transport value; falling back to {}. valid: velocity | redis | both",
                    network.transport().name().toLowerCase(java.util.Locale.ROOT));
        }
        return switch (network.transport()) {
            case VELOCITY -> {
                PluginMessagingTransport proxy = pluginMessaging(plugin, network, scheduler, receipts, log);
                yield new Carriers(proxy, proxy, null);
            }
            case REDIS -> {
                BusTransport redis = redis(plugin, network, scheduler, log);
                BusTransport proxyWord =
                        new ProxyWordTransport(pluginMessaging(plugin, network, scheduler, receipts, log));
                yield new Carriers(new CompositeBusTransport(proxyWord, redis), null, redis);
            }
            case BOTH -> {
                PluginMessagingTransport proxy = pluginMessaging(plugin, network, scheduler, receipts, log);
                BusTransport redis = redis(plugin, network, scheduler, log);
                yield new Carriers(new CompositeBusTransport(proxy, redis), proxy, redis);
            }
        };
    }

    private static PluginMessagingTransport pluginMessaging(
            Plugin plugin, NetworkConfig network, Scheduler scheduler, CarrierReceipts receipts, Logger log) {
        return new PluginMessagingTransport(
                plugin,
                scheduler,
                network.channel(),
                network.outboundQueueSize(),
                network.peerLivenessWindow(),
                network.busSecret(),
                receipts,
                log);
    }

    private static BusTransport redis(Plugin plugin, NetworkConfig network, Scheduler scheduler, Logger log) {
        return new DeferredRedisTransport(plugin, network.redis(), scheduler, log);
    }

    private record Carriers(
            BusTransport transport,
            @org.jspecify.annotations.Nullable PluginMessagingTransport proxy,
            @org.jspecify.annotations.Nullable BusTransport redis) {

        static final Carriers NONE = new Carriers(new LocalOnlyBusTransport(), null, null);
    }

    public static final class Wired {

        private final Bus bus;
        private final @org.jspecify.annotations.Nullable Lifecycle lifecycle;
        private final @org.jspecify.annotations.Nullable ClusterPeers peers;
        private final @org.jspecify.annotations.Nullable DuplicateServerNames duplicates;
        private final NetworkConfig network;
        private final Carriers carriers;
        private final Scheduler scheduler;

        private enum Phase {
            PENDING,
            STARTED,
            STOPPED
        }

        private final java.util.concurrent.atomic.AtomicReference<Phase> phase =
                new java.util.concurrent.atomic.AtomicReference<>(Phase.PENDING);

        private Wired(
                Bus bus,
                @org.jspecify.annotations.Nullable Lifecycle lifecycle,
                @org.jspecify.annotations.Nullable ClusterPeers peers,
                @org.jspecify.annotations.Nullable DuplicateServerNames duplicates,
                NetworkConfig network,
                Carriers carriers,
                Scheduler scheduler) {
            this.bus = Objects.requireNonNull(bus, "bus");
            this.lifecycle = lifecycle;
            this.peers = peers;
            this.duplicates = duplicates;
            this.network = Objects.requireNonNull(network, "network");
            this.carriers = Objects.requireNonNull(carriers, "carriers");
            this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        }

        public Bus bus() {
            return bus;
        }

        public BusHealth health() {
            return new WiredHealth(network, carriers);
        }

        public java.util.Optional<ClusterPeers> peers() {
            return java.util.Optional.ofNullable(peers);
        }

        public java.util.Optional<DuplicateServerNames> duplicateServerNames() {
            return java.util.Optional.ofNullable(duplicates);
        }

        public void start() {
            if (lifecycle == null) {
                return;
            }
            scheduler.onGlobal(() -> {
                if (phase.compareAndSet(Phase.PENDING, Phase.STARTED)) {
                    lifecycle.start();
                }
            });
        }

        public void stop() {
            if (lifecycle == null) {
                return;
            }
            if (phase.getAndSet(Phase.STOPPED) == Phase.STARTED) {
                lifecycle.stop();
            }
        }
    }

    private record Lifecycle(BusCore core, ClusterHeartbeat heartbeat, Logger log, NetworkConfig network) {

        private Lifecycle {
            Objects.requireNonNull(core, "core");
            Objects.requireNonNull(heartbeat, "heartbeat");
            Objects.requireNonNull(log, "log");
            Objects.requireNonNull(network, "network");
        }

        void start() {
            core.start();
            heartbeat.start();
            log.info(
                    "network sync enabled on channel {} as server-id {}{}",
                    network.channel(),
                    network.serverId(),
                    network.busSecretProblem().isPresent() ? "; proxy carrier OFF (set network.bus.secret)" : "");
        }

        void stop() {
            heartbeat.stop();
            core.stop();
        }
    }

    private record WiredHealth(NetworkConfig network, Carriers carriers) implements BusHealth {

        private WiredHealth {
            Objects.requireNonNull(network, "network");
            Objects.requireNonNull(carriers, "carriers");
        }

        @Override
        public boolean enabled() {
            return network.enabled();
        }

        @Override
        public String transport() {
            return network.transport().name().toLowerCase(java.util.Locale.ROOT);
        }

        @Override
        public java.util.Optional<ProxyLink> proxy() {
            return java.util.Optional.ofNullable(carriers.proxy()).map(PluginMessagingTransport::link);
        }

        @Override
        public java.util.Optional<Boolean> redisConnected() {
            return java.util.Optional.ofNullable(carriers.redis()).map(BusTransport::healthy);
        }

        @Override
        public java.time.Duration answerWindow() {
            return network.peerLivenessWindow();
        }
    }
}
