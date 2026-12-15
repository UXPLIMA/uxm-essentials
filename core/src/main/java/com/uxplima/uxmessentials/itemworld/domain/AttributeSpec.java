package com.uxplima.uxmessentials.itemworld.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public record AttributeSpec(String attributeId, double amount, String slotGroup) {

    public static final String DEFAULT_SLOT = "any";

    private static final String DEFAULT_NAMESPACE = "minecraft";

    public AttributeSpec {
        Objects.requireNonNull(attributeId, "attributeId");
        Objects.requireNonNull(slotGroup, "slotGroup");
        if (!Double.isFinite(amount)) {
            throw new IllegalArgumentException("amount must be finite: " + amount);
        }
    }

    public static Optional<AttributeSpec> of(String rawAttribute, double amount, @Nullable String rawSlot) {
        if (rawAttribute == null || rawAttribute.isBlank() || !Double.isFinite(amount)) {
            return Optional.empty();
        }
        String slot = rawSlot == null || rawSlot.isBlank()
                ? DEFAULT_SLOT
                : rawSlot.trim().toLowerCase(Locale.ROOT);
        return Optional.of(new AttributeSpec(normaliseId(rawAttribute), amount, slot));
    }

    private static String normaliseId(String raw) {
        String name = raw.trim().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        String flat = dot >= 0 ? name.substring(dot + 1) : name;
        return flat.indexOf(':') < 0 ? DEFAULT_NAMESPACE + ":" + flat : flat;
    }
}
