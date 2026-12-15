package com.uxplima.uxmessentials.bootstrap.health;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DatabaseHealthCheck implements HealthCheck {

    private final Persistence persistence;

    public DatabaseHealthCheck(Persistence persistence) {
        this.persistence = Objects.requireNonNull(persistence, "persistence");
    }

    @Override
    public String name() {
        return "database";
    }

    @Override
    public HealthResult check() {
        Persistence.Probe probe = persistence.probe();
        if (!probe.reachable()) {
            return HealthResult.fail("cannot reach the " + probe.backend() + " database");
        }
        String version = probe.schemaVersion().map(v -> "schema v" + v).orElse("schema version unknown");
        return HealthResult.ok(probe.backend() + " reachable, " + version);
    }
}
