package com.uxplima.uxmessentials.worlds.domain;

public enum AccessDecision {
    ALLOWED,
    DENIED_PERMISSION,
    DENIED_FULL;

    public boolean allowed() {
        return this == ALLOWED;
    }
}
