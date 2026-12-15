package com.uxplima.uxmessentials.bootstrap.health;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.adapter.outbound.bus.DuplicateServerNames;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.NetworkConfig;
import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ServerNameHealthCheck implements HealthCheck {

    private final DuplicateServerNames duplicates;

    public ServerNameHealthCheck(DuplicateServerNames duplicates) {
        this.duplicates = Objects.requireNonNull(duplicates, "duplicates");
    }

    @Override
    public String name() {
        return "server-name";
    }

    @Override
    public HealthResult check() {
        String name = duplicates.serverName();
        if (duplicates.seen()) {
            return HealthResult.fail("another backend also uses the name " + name
                    + ", so neither receives the other's sync. Set a unique network.server-name in config.conf"
                    + " on one of them and restart it");
        }
        if (NetworkConfig.isDefaultServerName(name)) {
            return HealthResult.warn(
                    "still the default " + name + ". Set a unique network.server-name in config.conf on every backend");
        }
        return HealthResult.ok(name);
    }
}
