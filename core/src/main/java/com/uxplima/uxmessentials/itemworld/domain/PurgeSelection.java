package com.uxplima.uxmessentials.itemworld.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public record PurgeSelection(Scope scope, int radius, Optional<String> typeId, Category category) {

    public static final int DEFAULT_MAX_RADIUS = 256;

    public enum Scope {
        RADIUS,
        WORLD
    }

    public enum Category {
        MONSTERS,
        NAMED_TYPE,
        ALL_ENTITIES
    }

    public PurgeSelection {
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(typeId, "typeId");
        Objects.requireNonNull(category, "category");
        if (scope == Scope.RADIUS && radius < 1) {
            throw new IllegalArgumentException("radius must be positive: " + radius);
        }
    }

    public static PurgeSelection butcher(int radius, int maxRadius) {
        return new PurgeSelection(Scope.RADIUS, clampRadius(radius, maxRadius), Optional.empty(), Category.MONSTERS);
    }

    public static PurgeSelection remove(String typeId, int radius, int maxRadius) {
        return new PurgeSelection(
                Scope.RADIUS, clampRadius(radius, maxRadius), normaliseType(typeId), Category.NAMED_TYPE);
    }

    public static PurgeSelection killAll(String typeId) {
        Optional<String> type = normaliseType(typeId);
        return new PurgeSelection(Scope.WORLD, 0, type, type.isEmpty() ? Category.ALL_ENTITIES : Category.NAMED_TYPE);
    }

    private static Optional<String> normaliseType(String typeId) {
        if (typeId == null || typeId.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(typeId.trim().toLowerCase(Locale.ROOT));
    }

    private static int clampRadius(int radius, int maxRadius) {
        int ceiling = maxRadius < 1 ? DEFAULT_MAX_RADIUS : maxRadius;
        int floored = Math.max(1, radius);
        return Math.min(floored, ceiling);
    }
}
