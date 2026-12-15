package com.uxplima.uxmessentials.messaging.domain;

import org.jspecify.annotations.Nullable;

public enum IgnoreScope {
    ALL,

    MESSAGES,

    MAIL;

    public static IgnoreScope fromStored(@Nullable String stored) {
        if (stored == null) {
            return ALL;
        }
        for (IgnoreScope scope : values()) {
            if (scope.name().equals(stored)) {
                return scope;
            }
        }
        return ALL;
    }

    public boolean blocksMessages() {
        return this == ALL || this == MESSAGES;
    }

    public boolean blocksMail() {
        return this == ALL || this == MAIL;
    }

    public boolean blocksRequests() {
        return this == ALL;
    }
}
