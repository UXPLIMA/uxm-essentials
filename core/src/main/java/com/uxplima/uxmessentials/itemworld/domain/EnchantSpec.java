package com.uxplima.uxmessentials.itemworld.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public record EnchantSpec(String enchantId, int level, boolean clamped) {

    public static final int DEFAULT_MAX_LEVEL = 32_767;

    private static final String DEFAULT_NAMESPACE = "minecraft";

    public EnchantSpec {
        Objects.requireNonNull(enchantId, "enchantId");
        if (level < 1) {
            throw new IllegalArgumentException("enchant level must be positive: " + level);
        }
    }

    public static Optional<EnchantSpec> of(String rawId, int requestedLevel, int maxLevel) {
        if (rawId == null || rawId.isBlank()) {
            return Optional.empty();
        }
        String normalised = normaliseId(rawId);
        int ceiling = maxLevel < 1 ? DEFAULT_MAX_LEVEL : maxLevel;
        int floored = Math.max(1, requestedLevel);
        int level = Math.min(floored, ceiling);
        return Optional.of(new EnchantSpec(normalised, level, level < floored));
    }

    public static Optional<EnchantSpec> forEdit(
            String rawId, int requestedLevel, int vanillaMax, boolean allowOverMax, int hardCeiling) {
        if (rawId == null || rawId.isBlank()) {
            return Optional.empty();
        }
        String normalised = normaliseId(rawId);
        int hard = hardCeiling < 1 ? DEFAULT_MAX_LEVEL : hardCeiling;
        int ceiling = allowOverMax ? hard : Math.min(Math.max(1, vanillaMax), hard);
        int floored = Math.max(1, requestedLevel);
        int level = Math.min(floored, ceiling);
        return Optional.of(new EnchantSpec(normalised, level, level < floored));
    }

    private static String normaliseId(String rawId) {
        String trimmed = rawId.trim().toLowerCase(Locale.ROOT);
        return trimmed.indexOf(':') < 0 ? DEFAULT_NAMESPACE + ":" + trimmed : trimmed;
    }
}
