package com.uxplima.uxmessentials.security.domain;

public record ClientVerdict(boolean allowed, boolean flagged) {

    public static ClientVerdict clear() {
        return new ClientVerdict(true, false);
    }

    public static ClientVerdict flag() {
        return new ClientVerdict(true, true);
    }

    public static ClientVerdict deny() {
        return new ClientVerdict(false, true);
    }
}
