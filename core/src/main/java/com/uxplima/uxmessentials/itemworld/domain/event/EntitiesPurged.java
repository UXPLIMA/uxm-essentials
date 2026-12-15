package com.uxplima.uxmessentials.itemworld.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.itemworld.domain.PurgeSelection;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.WorldRef;

public record EntitiesPurged(PlayerRef actor, PurgeSelection selection, WorldRef world, int removed, Instant at)
        implements ItemWorldEvent {

    public EntitiesPurged {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(selection, "selection");
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(at, "at");
        if (removed < 0) {
            throw new IllegalArgumentException("removed count must be non-negative: " + removed);
        }
    }
}
