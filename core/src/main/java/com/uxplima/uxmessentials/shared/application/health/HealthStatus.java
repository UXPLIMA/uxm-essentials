package com.uxplima.uxmessentials.shared.application.health;

public enum HealthStatus {
    OK,

    WARN,

    FAIL;

    public HealthStatus worst(HealthStatus other) {
        return compareTo(other) >= 0 ? this : other;
    }
}
