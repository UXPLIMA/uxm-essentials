package com.uxplima.uxmessentials.kits.domain;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record KitVariant(String permission, List<KitItem> items, Optional<Duration> cooldown, Optional<KitCost> cost) {

    public KitVariant {
        Objects.requireNonNull(permission, "permission");
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(cooldown, "cooldown");
        Objects.requireNonNull(cost, "cost");
        if (permission.isBlank()) {
            throw new IllegalArgumentException("kit variant permission must not be blank");
        }
        if (items.isEmpty()) {
            throw new IllegalArgumentException("kit variant must grant at least one item: " + permission);
        }
        if (cooldown.isPresent() && cooldown.get().isNegative()) {
            throw new IllegalArgumentException("kit variant cooldown must not be negative: " + cooldown.get());
        }
        items = List.copyOf(items);
    }

    public static KitVariant of(String permission, List<KitItem> items) {
        return new KitVariant(permission, items, Optional.empty(), Optional.empty());
    }
}
