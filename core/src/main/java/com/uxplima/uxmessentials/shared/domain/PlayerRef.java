package com.uxplima.uxmessentials.shared.domain;

import java.util.Objects;
import java.util.UUID;

public record PlayerRef(UUID uuid, String name) {

    public static final UUID SYSTEM_UUID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    public PlayerRef {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(name, "name");
    }

    public static PlayerRef system(String name) {
        return new PlayerRef(SYSTEM_UUID, name);
    }

    public boolean isSystem() {
        return SYSTEM_UUID.equals(uuid);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof PlayerRef ref && uuid.equals(ref.uuid);
    }

    @Override
    public int hashCode() {
        return uuid.hashCode();
    }
}
