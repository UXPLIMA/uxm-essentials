package com.uxplima.uxmessentials.bootstrap.health;

import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UpdateHealthCheck implements HealthCheck {

    private final boolean updateCheckEnabled;

    public UpdateHealthCheck(boolean updateCheckEnabled) {
        this.updateCheckEnabled = updateCheckEnabled;
    }

    @Override
    public String name() {
        return "update-check";
    }

    @Override
    public HealthResult check() {
        return updateCheckEnabled
                ? HealthResult.ok("update checker enabled. Newer releases are announced to the console")
                : HealthResult.ok("update checker disabled in config");
    }
}
