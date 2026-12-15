package com.uxplima.uxmessentials.kits.domain;

import java.util.Objects;

public record KitItem(String data, int amount, java.util.Optional<Integer> slot) {

    public KitItem {
        Objects.requireNonNull(data, "data");
        Objects.requireNonNull(slot, "slot");
        if (data.isBlank()) {
            throw new IllegalArgumentException("kit item data must not be blank");
        }
        if (amount < 1) {
            throw new IllegalArgumentException("kit item amount must be >= 1: " + amount);
        }
        if (slot.isPresent() && (slot.get() < 0 || slot.get() > 40)) {
            throw new IllegalArgumentException("kit item slot must be between 0 and 40: " + slot.get());
        }
    }

    public KitItem(String data, int amount) {
        this(data, amount, java.util.Optional.empty());
    }

    public static KitItem of(String data, int amount) {
        return new KitItem(data, amount, java.util.Optional.empty());
    }

    public static KitItem of(String data, int amount, java.util.Optional<Integer> slot) {
        return new KitItem(data, amount, slot);
    }
}
