package com.uxplima.uxmessentials.messaging.domain;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record IgnoreEntry(PlayerRef ignored, IgnoreScope scope) {

    public IgnoreEntry {
        Objects.requireNonNull(ignored, "ignored");
        Objects.requireNonNull(scope, "scope");
    }

    public static IgnoreEntry all(PlayerRef ignored) {
        return new IgnoreEntry(ignored, IgnoreScope.ALL);
    }
}
