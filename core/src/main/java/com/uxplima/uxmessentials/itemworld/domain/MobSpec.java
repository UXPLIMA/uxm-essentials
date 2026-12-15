package com.uxplima.uxmessentials.itemworld.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public record MobSpec(String typeId, int amount) {

    public static final int DEFAULT_CAP = 64;

    public MobSpec {
        Objects.requireNonNull(typeId, "typeId");
        if (typeId.isBlank()) {
            throw new IllegalArgumentException("mob type id must not be blank");
        }
        if (amount < 1) {
            throw new IllegalArgumentException("spawn amount must be positive: " + amount);
        }
    }

    public static Optional<MobSpec> of(String rawType, int requested, int cap) {
        if (rawType == null || rawType.isBlank()) {
            return Optional.empty();
        }
        int ceiling = cap < 1 ? DEFAULT_CAP : cap;
        if (requested < 1 || requested > ceiling) {
            return Optional.empty();
        }
        return Optional.of(new MobSpec(rawType.trim().toLowerCase(Locale.ROOT), requested));
    }
}
