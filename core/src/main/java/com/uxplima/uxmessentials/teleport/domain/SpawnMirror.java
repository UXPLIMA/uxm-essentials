package com.uxplima.uxmessentials.teleport.domain;

import java.util.Objects;
import java.util.UUID;

public record SpawnMirror(UUID sourceWorld, UUID targetWorld) {

    public SpawnMirror {
        Objects.requireNonNull(sourceWorld, "sourceWorld");
        Objects.requireNonNull(targetWorld, "targetWorld");
        if (sourceWorld.equals(targetWorld)) {
            throw new IllegalArgumentException("a spawn mirror must point at a different world");
        }
    }
}
