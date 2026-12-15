package com.uxplima.uxmessentials.shared.application.teleport;

public enum TeleportOutcome {
    LANDED,

    CANCELLED,

    SUPERSEDED,

    REFUSED,

    MISSED,

    RETIRED;

    public boolean landed() {
        return this == LANDED;
    }
}
