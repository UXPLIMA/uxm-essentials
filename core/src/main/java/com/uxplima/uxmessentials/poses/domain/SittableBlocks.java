package com.uxplima.uxmessentials.poses.domain;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class SittableBlocks {

    private static final double HALF_BLOCK = 0.5;

    private static final double CARPET_LIP = 0.0625;

    private static final double FULL_BLOCK = 1.0;

    private final List<String> patterns;

    public SittableBlocks(List<String> patterns) {
        Objects.requireNonNull(patterns, "patterns");
        this.patterns = patterns.stream()
                .map(pattern -> pattern.toUpperCase(Locale.ROOT))
                .toList();
    }

    public boolean isSittable(String materialName) {
        Objects.requireNonNull(materialName, "materialName");
        String upper = materialName.toUpperCase(Locale.ROOT);
        return patterns.stream().anyMatch(pattern -> matches(pattern, upper));
    }

    public double seatOffset(String materialName) {
        Objects.requireNonNull(materialName, "materialName");
        String upper = materialName.toUpperCase(Locale.ROOT);
        if (upper.endsWith("_STAIRS") || upper.endsWith("_SLAB")) {
            return HALF_BLOCK;
        }
        if (upper.endsWith("_CARPET")) {
            return CARPET_LIP;
        }
        return FULL_BLOCK;
    }

    public boolean facingApplies(String materialName) {
        Objects.requireNonNull(materialName, "materialName");
        return materialName.toUpperCase(Locale.ROOT).endsWith("_STAIRS");
    }

    private static boolean matches(String pattern, String candidate) {
        if (pattern.startsWith("*")) {
            return candidate.endsWith(pattern.substring(1));
        }
        if (pattern.endsWith("*")) {
            return candidate.startsWith(pattern.substring(0, pattern.length() - 1));
        }
        return pattern.equals(candidate);
    }
}
