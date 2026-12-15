package com.uxplima.uxmessentials.shared.domain;

import java.util.Objects;
import java.util.UUID;

public record PlayerName(UUID uuid, String name, long lastSeen) {

    public PlayerName {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(name, "name");
    }

    public PlayerRef ref() {
        return new PlayerRef(uuid, name);
    }
}
