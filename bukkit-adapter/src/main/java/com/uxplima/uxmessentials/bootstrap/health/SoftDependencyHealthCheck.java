package com.uxplima.uxmessentials.bootstrap.health;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import com.uxplima.uxmessentials.shared.adapter.outbound.bus.NetworkConfig;
import com.uxplima.uxmessentials.shared.adapter.outbound.integration.Integration;
import com.uxplima.uxmessentials.shared.adapter.outbound.integration.IntegrationCatalog;
import com.uxplima.uxmessentials.shared.adapter.outbound.integration.IntegrationFamily;
import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import com.uxplima.uxmessentials.shared.application.health.HealthStatus;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.domain.message.DoctorMessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SoftDependencyHealthCheck implements HealthCheck {

    private static final int REDIS_PROBE_TIMEOUT_MILLIS = 750;

    private final PluginManager plugins;
    private final ConfigStore config;

    public SoftDependencyHealthCheck(PluginManager plugins, ConfigStore config) {
        this.plugins = Objects.requireNonNull(plugins, "plugins");
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public String name() {
        return "soft-dependencies";
    }

    @Override
    public HealthResult check() {
        List<MessageLine> lines = new ArrayList<>(integrations());
        boolean warn = appendRedis(lines);
        return new HealthResult(warn ? HealthStatus.WARN : HealthStatus.OK, lines);
    }

    private List<MessageLine> integrations() {
        int present = 0;
        List<MessageLine> families = new ArrayList<>();
        for (Map.Entry<IntegrationFamily, List<Integration>> family :
                IntegrationCatalog.byFamily().entrySet()) {
            List<String> installed = family.getValue().stream()
                    .map(Integration::plugin)
                    .filter(this::installed)
                    .toList();
            present += installed.size();
            if (!installed.isEmpty()) {
                families.add(MessageLine.of(family.getKey().line(), "plugins", String.join(", ", installed)));
            }
        }
        families.addFirst(MessageLine.of(
                DoctorMessageKey.PLUGINS_COUNT,
                "present",
                present,
                "total",
                IntegrationCatalog.all().size()));
        return families;
    }

    private boolean installed(String pluginName) {
        Plugin plugin = plugins.getPlugin(pluginName);
        return plugin != null && plugin.isEnabled();
    }

    private boolean appendRedis(List<MessageLine> lines) {
        NetworkConfig network = NetworkConfig.from(config);
        if (!network.enabled() || !usesRedis(network.transport())) {
            return false;
        }
        String host = network.redis().host();
        int port = network.redis().port();
        boolean reachable = redisReachable(host, port);
        lines.add(MessageLine.of(
                reachable ? DoctorMessageKey.PLUGINS_REDIS_UP : DoctorMessageKey.PLUGINS_REDIS_DOWN,
                "address",
                host + ":" + port));
        return !reachable;
    }

    private static boolean usesRedis(NetworkConfig.Transport transport) {
        return transport == NetworkConfig.Transport.REDIS || transport == NetworkConfig.Transport.BOTH;
    }

    private static boolean redisReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), REDIS_PROBE_TIMEOUT_MILLIS);
            return true;
        } catch (IOException unreachable) {
            return false;
        }
    }
}
