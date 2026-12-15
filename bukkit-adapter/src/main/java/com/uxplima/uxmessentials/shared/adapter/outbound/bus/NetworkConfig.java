package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.domain.LocalServer;
import com.uxplima.uxmessentials.shared.domain.ServerScope;
import com.uxplima.uxmessentials.shared.network.BusChannel;
import com.uxplima.uxmessentials.shared.network.BusSecret;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record NetworkConfig(
        boolean enabled,
        String serverId,
        String channel,
        int outboundQueueSize,
        int heartbeatSeconds,
        Transport transport,
        boolean transportRecognized,
        Redis redis,
        int cacheRefreshSeconds,
        List<String> sharedSets,
        BusSecret busSecret) {

    private static final int DEFAULT_QUEUE = 256;
    private static final int DEFAULT_HEARTBEAT_SECONDS = 30;
    private static final int DEFAULT_CACHE_REFRESH_SECONDS = 300;
    public static final String DEFAULT_SERVER_ID = "server-1";

    public static final String UNSCOPED_SERVER_NAME = "unscoped";

    public NetworkConfig {
        Objects.requireNonNull(serverId, "serverId");
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(transport, "transport");
        Objects.requireNonNull(redis, "redis");
        Objects.requireNonNull(busSecret, "busSecret");
        if (serverId.isBlank()) {
            throw new IllegalArgumentException("server-id must not be blank");
        }
        if (outboundQueueSize < 1) {
            throw new IllegalArgumentException("outbound-queue-size must be positive: " + outboundQueueSize);
        }
        if (heartbeatSeconds < 1) {
            throw new IllegalArgumentException("heartbeat-seconds must be positive: " + heartbeatSeconds);
        }
        if (cacheRefreshSeconds < 0) {
            throw new IllegalArgumentException("cache-refresh-seconds must not be negative: " + cacheRefreshSeconds);
        }
        sharedSets = List.copyOf(sharedSets);
    }

    public LocalServer localServer() {
        return new LocalServer(serverId, sharedSets);
    }

    public static boolean isDefaultServerName(String serverName) {
        return DEFAULT_SERVER_ID.equals(serverName);
    }

    public java.util.Optional<String> recordedServer() {
        return enabled && !isDefaultServerName(serverId) ? java.util.Optional.of(serverId) : java.util.Optional.empty();
    }

    public java.time.Duration heartbeatInterval() {
        return java.time.Duration.ofSeconds(heartbeatSeconds);
    }

    public java.time.Duration peerLivenessWindow() {
        return heartbeatInterval().multipliedBy(3);
    }

    public java.time.Duration cacheRefreshInterval() {
        return java.time.Duration.ofSeconds(cacheRefreshSeconds);
    }

    public boolean relaysThroughProxy() {
        return transport != Transport.REDIS;
    }

    public java.util.Optional<String> busSecretProblem() {
        if (!enabled || !relaysThroughProxy() || busSecret.usable()) {
            return java.util.Optional.empty();
        }
        String state =
                switch (busSecret.state()) {
                    case BLANK -> "is not set";
                    case SHORT -> "is shorter than " + BusSecret.MIN_LENGTH + " characters";
                    case PLACEHOLDER -> "is the example from the documentation, not a secret of your own";
                    case WEAK -> "repeats too few different characters to be hard to guess";
                    case USABLE -> "is usable";
                };
        return java.util.Optional.of("network.bus.secret in config.conf " + state + ", so this backend neither sends"
                + " nor accepts bus frames through the proxy: a player's client can write on that channel too, and"
                + " only a signature tells the two apart. Put the same " + BusSecret.MIN_LENGTH
                + " or more random characters (openssl rand -hex 32) on every backend (the proxy needs none) and"
                + " restart");
    }

    public enum Transport {
        VELOCITY,
        REDIS,
        BOTH;

        static java.util.Optional<Transport> parse(String raw) {
            Objects.requireNonNull(raw, "raw");
            String normalized = raw.trim().toUpperCase(Locale.ROOT);
            for (Transport value : values()) {
                if (value.name().equals(normalized)) {
                    return java.util.Optional.of(value);
                }
            }
            return java.util.Optional.empty();
        }
    }

    public record Redis(String host, int port, String password, String channel, int db) {

        private static final String DEFAULT_HOST = "127.0.0.1";
        private static final int DEFAULT_PORT = 6379;
        private static final String DEFAULT_CHANNEL = "uxmessentials:bus";

        public Redis {
            Objects.requireNonNull(host, "host");
            Objects.requireNonNull(password, "password");
            Objects.requireNonNull(channel, "channel");
        }

        @Override
        public String toString() {
            return "Redis[host=" + host + ", port=" + port + ", password=" + (password.isEmpty() ? "blank" : "set")
                    + ", channel=" + channel + ", db=" + db + "]";
        }

        static Redis from(ConfigStore config) {
            return new Redis(
                    config.getString("network.redis.host", DEFAULT_HOST),
                    config.getInt("network.redis.port", DEFAULT_PORT),
                    config.getString("network.redis.password", ""),
                    config.getString("network.redis.channel", DEFAULT_CHANNEL),
                    config.getInt("network.redis.db", 0));
        }
    }

    public static NetworkConfig from(ConfigStore config) {
        return from(config, problem -> {});
    }

    public static NetworkConfig from(ConfigStore config, Consumer<String> problems) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(problems, "problems");
        if (config.isScoped()) {
            throw new IllegalArgumentException("the network block is read from the root config.conf, not a module's");
        }
        boolean enabled = config.getBoolean("network.enabled", false);
        String serverId =
                config.getString("network.server-name", config.getString("network.server-id", DEFAULT_SERVER_ID));
        String channel = config.getString("network.bus-channel", BusChannel.FULL);
        int queue = Math.max(1, config.getInt("network.bus.outbound-queue-size", DEFAULT_QUEUE));
        int heartbeat = Math.max(1, config.getInt("network.heartbeat-seconds", DEFAULT_HEARTBEAT_SECONDS));
        String rawTransport = config.getString("network.transport", Transport.VELOCITY.name());
        java.util.Optional<Transport> parsed = Transport.parse(rawTransport);
        int cacheRefresh = Math.max(0, config.getInt("network.cache-refresh-seconds", DEFAULT_CACHE_REFRESH_SECONDS));
        List<String> sets = new ArrayList<>();
        for (String written : config.getStringList("network.shared-sets", List.of())) {
            String set = written.strip();
            if (!ServerScope.isScope("set:" + set)) {
                problems.accept(
                        "network.shared-sets: " + written
                                + " is not a set name (letters A to Z, digits, _ . - and at most 64 characters); it is ignored");
            } else if (!sets.contains(set)) {
                sets.add(set);
            }
        }
        String name = serverId.isBlank() ? DEFAULT_SERVER_ID : serverId;
        if (name.equals(UNSCOPED_SERVER_NAME)) {
            problems.accept("network.server-name: " + name
                    + " is the name rows of no known server are kept under, so nothing can be recorded as this"
                    + " server's own; give it another name");
        }
        if (!ServerScope.isScope("server:" + name)) {
            problems.accept("network.server-name: " + name
                    + " cannot be a scope (letters A to Z, digits, _ . - and at most 64 characters), so nothing can be"
                    + " scoped to this server alone; its shared sets and the whole network still apply");
        }
        return new NetworkConfig(
                enabled,
                serverId.isBlank() ? DEFAULT_SERVER_ID : serverId,
                channel,
                queue,
                heartbeat,
                parsed.orElse(Transport.VELOCITY),
                parsed.isPresent(),
                Redis.from(config),
                cacheRefresh,
                sets,
                BusSecret.of(config.getString("network.bus.secret", "")));
    }
}
