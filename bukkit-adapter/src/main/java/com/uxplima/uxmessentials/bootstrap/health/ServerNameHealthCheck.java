package com.uxplima.uxmessentials.bootstrap.health;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.adapter.outbound.bus.DuplicateServerNames;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.NetworkConfig;
import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import com.uxplima.uxmessentials.shared.domain.message.DoctorMessageKey;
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
            return HealthResult.fail(DoctorMessageKey.SERVER_NAME_TAKEN, "name", name);
        }
        return NetworkConfig.isDefaultServerName(name)
                ? HealthResult.warn(DoctorMessageKey.SERVER_NAME_DEFAULT, "name", name)
                : HealthResult.ok(DoctorMessageKey.SERVER_NAME_FINE, "name", name);
    }
}
