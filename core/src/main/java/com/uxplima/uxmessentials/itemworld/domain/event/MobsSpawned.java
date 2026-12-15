package com.uxplima.uxmessentials.itemworld.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.itemworld.domain.MobSpec;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.WorldRef;

public record MobsSpawned(PlayerRef actor, MobSpec spec, WorldRef world, int spawned, Instant at)
        implements ItemWorldEvent {

    public MobsSpawned {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(at, "at");
        if (spawned < 0) {
            throw new IllegalArgumentException("spawned count must be non-negative: " + spawned);
        }
    }
}
