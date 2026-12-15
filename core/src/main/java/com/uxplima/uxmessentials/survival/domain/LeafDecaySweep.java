package com.uxplima.uxmessentials.survival.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

public final class LeafDecaySweep {

    private final int radius;
    private final int supportDistance;
    private final int maxLeaves;

    public LeafDecaySweep(int radius, int supportDistance, int maxLeaves) {
        if (radius < 1) {
            throw new IllegalArgumentException("radius must be at least 1: " + radius);
        }
        if (supportDistance < 1) {
            throw new IllegalArgumentException("supportDistance must be at least 1: " + supportDistance);
        }
        if (maxLeaves < 1) {
            throw new IllegalArgumentException("maxLeaves must be at least 1: " + maxLeaves);
        }
        this.radius = radius;
        this.supportDistance = supportDistance;
        this.maxLeaves = maxLeaves;
    }

    public List<BlockPos> unsupportedLeaves(
            BlockPos origin, Predicate<BlockPos> isLog, Predicate<BlockPos> isDecayableLeaf) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(isLog, "isLog");
        Objects.requireNonNull(isDecayableLeaf, "isDecayableLeaf");
        List<BlockPos> decaying = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (isDecayableLeaf.test(pos) && !hasLogWithin(pos, isLog)) {
                        decaying.add(pos);
                        if (decaying.size() >= maxLeaves) {
                            return List.copyOf(decaying);
                        }
                    }
                }
            }
        }
        return List.copyOf(decaying);
    }

    private boolean hasLogWithin(BlockPos leaf, Predicate<BlockPos> isLog) {
        for (int dx = -supportDistance; dx <= supportDistance; dx++) {
            for (int dy = -supportDistance; dy <= supportDistance; dy++) {
                for (int dz = -supportDistance; dz <= supportDistance; dz++) {
                    if (isLog.test(leaf.offset(dx, dy, dz))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
