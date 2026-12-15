package com.uxplima.uxmessentials.kits.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record KitCategory(
        String id,
        String displayName,
        Optional<String> displayMaterial,
        List<String> displayLore,
        int slot,
        Optional<String> parentCategoryId) {

    public KitCategory {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(displayMaterial, "displayMaterial");
        Objects.requireNonNull(displayLore, "displayLore");
        Objects.requireNonNull(parentCategoryId, "parentCategoryId");
        displayLore = List.copyOf(displayLore);
    }

    public KitCategory withDisplayName(String value) {
        Objects.requireNonNull(value, "value");
        return new KitCategory(id, value, displayMaterial, displayLore, slot, parentCategoryId);
    }

    public KitCategory withDisplayMaterial(Optional<String> value) {
        Objects.requireNonNull(value, "value");
        return new KitCategory(id, displayName, value, displayLore, slot, parentCategoryId);
    }

    public KitCategory withDisplayLore(List<String> value) {
        Objects.requireNonNull(value, "value");
        return new KitCategory(id, displayName, displayMaterial, value, slot, parentCategoryId);
    }

    public KitCategory withSlot(int value) {
        return new KitCategory(id, displayName, displayMaterial, displayLore, value, parentCategoryId);
    }

    public KitCategory withParentCategoryId(Optional<String> value) {
        Objects.requireNonNull(value, "value");
        return new KitCategory(id, displayName, displayMaterial, displayLore, slot, value);
    }
}
