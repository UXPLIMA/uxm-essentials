package com.uxplima.uxmessentials.guard.domain;

import java.util.Objects;

public record RegionKey(String world, RegionId id) {

    public RegionKey {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(id, "id");
        if (world.isBlank()) {
            throw new IllegalArgumentException("world must not be blank");
        }
    }

    @Override
    public String toString() {
        return world + ":" + id;
    }
}
