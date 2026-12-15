package com.uxplima.uxmessentials.npc.domain;

import java.util.Locale;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public enum EquipmentSlot {
    MAINHAND,
    OFFHAND,
    HEAD,
    CHEST,
    LEGS,
    FEET;

    public static Optional<EquipmentSlot> parse(@Nullable String word) {
        if (word == null || word.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(EquipmentSlot.valueOf(word.strip().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            return Optional.empty();
        }
    }
}
