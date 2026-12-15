package com.uxplima.uxmessentials.guard.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public record HistoryEntry(
        long id,
        Instant at,
        String actor,
        RegionKey key,
        String change,
        @Nullable Region before,
        @Nullable Region after) {

    public HistoryEntry {
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(change, "change");
        if (before == null && after == null) {
            throw new IllegalArgumentException("a history entry needs a before or an after");
        }
    }

    public Optional<Region> beforeRegion() {
        return Optional.ofNullable(before);
    }

    public Optional<Region> afterRegion() {
        return Optional.ofNullable(after);
    }
}
