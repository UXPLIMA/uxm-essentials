package com.uxplima.uxmessentials.survival.domain;

import java.util.Collection;
import java.util.Objects;
import java.util.function.Predicate;

public final class NaturalTree {

    private NaturalTree() {}

    public static boolean hasNaturalLeaf(Collection<BlockPos> logs, Predicate<BlockPos> isNaturalLeaf) {
        Objects.requireNonNull(logs, "logs");
        Objects.requireNonNull(isNaturalLeaf, "isNaturalLeaf");
        for (BlockPos log : logs) {
            if (naturalLeafBeside(log, isNaturalLeaf)) {
                return true;
            }
        }
        return false;
    }

    private static boolean naturalLeafBeside(BlockPos log, Predicate<BlockPos> isNaturalLeaf) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if ((dx != 0 || dy != 0 || dz != 0) && isNaturalLeaf.test(log.offset(dx, dy, dz))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
