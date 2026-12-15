package com.uxplima.uxmessentials.customcommands.domain;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ChainDepth {

    private final ConcurrentHashMap<UUID, Integer> depth = new ConcurrentHashMap<>();
    private final int max;

    public ChainDepth(int max) {
        if (max < 1) {
            throw new IllegalArgumentException("max chain depth must be at least 1: " + max);
        }
        this.max = max;
    }

    public boolean enter(UUID who) {
        Objects.requireNonNull(who, "who");
        AtomicBoolean granted = new AtomicBoolean();
        depth.compute(who, (key, current) -> {
            int now = current == null ? 0 : current;
            if (now >= max) {
                return now;
            }
            granted.set(true);
            return now + 1;
        });
        return granted.get();
    }

    public void exit(UUID who) {
        Objects.requireNonNull(who, "who");
        depth.compute(who, (key, current) -> current == null || current <= 1 ? null : current - 1);
    }

    public void clear() {
        depth.clear();
    }

    public int tracked() {
        return depth.size();
    }

    public int max() {
        return max;
    }
}
