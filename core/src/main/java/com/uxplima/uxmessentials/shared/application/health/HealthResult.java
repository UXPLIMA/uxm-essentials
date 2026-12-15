package com.uxplima.uxmessentials.shared.application.health;

import java.util.Objects;

public record HealthResult(HealthStatus status, String message) {

    public HealthResult {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(message, "message");
    }

    public static HealthResult ok(String message) {
        return new HealthResult(HealthStatus.OK, message);
    }

    public static HealthResult warn(String message) {
        return new HealthResult(HealthStatus.WARN, message);
    }

    public static HealthResult fail(String message) {
        return new HealthResult(HealthStatus.FAIL, message);
    }
}
