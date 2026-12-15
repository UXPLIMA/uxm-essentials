package com.uxplima.uxmessentials.economy.domain;

public enum SweepState {
    RUNNING,
    PAUSED,
    DONE,
    CANCELLED,
    FAILED;

    public boolean unfinished() {
        return this == RUNNING || this == PAUSED;
    }
}
