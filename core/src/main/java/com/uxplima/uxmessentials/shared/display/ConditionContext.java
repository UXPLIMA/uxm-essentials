package com.uxplima.uxmessentials.shared.display;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;

public record ConditionContext(
        Predicate<String> hasPermission,
        String worldName,
        String gamemode,
        Function<String, String> resolvePlaceholders) {

    public ConditionContext {
        Objects.requireNonNull(hasPermission, "hasPermission");
        Objects.requireNonNull(worldName, "worldName");
        Objects.requireNonNull(gamemode, "gamemode");
        Objects.requireNonNull(resolvePlaceholders, "resolvePlaceholders");
    }
}
