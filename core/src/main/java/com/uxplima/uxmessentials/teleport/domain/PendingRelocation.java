package com.uxplima.uxmessentials.teleport.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record PendingRelocation(
        UUID player,
        String server,
        UUID world,
        double x,
        double y,
        double z,
        float yaw,
        float pitch,
        Instant createdAt,
        UUID actor,
        int misses) {

    public PendingRelocation {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(actor, "actor");
        if (misses < 0) {
            throw new IllegalArgumentException("misses must not be negative: " + misses);
        }
        createdAt = Instant.ofEpochMilli(createdAt.toEpochMilli());
    }

    public PendingRelocation missedOnce() {
        return new PendingRelocation(player, server, world, x, y, z, yaw, pitch, createdAt, actor, misses + 1);
    }
}
