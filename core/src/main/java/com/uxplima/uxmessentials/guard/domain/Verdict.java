package com.uxplima.uxmessentials.guard.domain;

public enum Verdict {
    ALLOW,
    DENY,
    UNSET;

    public boolean allowed() {
        return this != DENY;
    }

    public static Verdict of(Effect effect) {
        return effect == Effect.ALLOW ? ALLOW : DENY;
    }
}
