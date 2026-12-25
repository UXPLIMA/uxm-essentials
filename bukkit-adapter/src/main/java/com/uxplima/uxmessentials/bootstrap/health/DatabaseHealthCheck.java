package com.uxplima.uxmessentials.bootstrap.health;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import com.uxplima.uxmessentials.shared.domain.message.DoctorMessageKey;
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
            return HealthResult.fail(DoctorMessageKey.DATABASE_UNREACHABLE, "backend", probe.backend());
        }
        return probe.schemaVersion()
                .map(version -> HealthResult.ok(
                        DoctorMessageKey.DATABASE_REACHABLE, "backend", probe.backend(), "version", version))
                .orElseGet(() -> HealthResult.ok(DoctorMessageKey.DATABASE_NO_VERSION, "backend", probe.backend()));
    }
}
