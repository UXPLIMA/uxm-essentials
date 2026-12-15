package com.uxplima.uxmessentials.warps.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record WarpCategory(
        String id,
        String displayName,
        Optional<String> displayMaterial,
        List<String> displayLore,
        int slot,
        Optional<String> parentCategoryId) {

    public WarpCategory {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(displayMaterial, "displayMaterial");
        Objects.requireNonNull(displayLore, "displayLore");
        Objects.requireNonNull(parentCategoryId, "parentCategoryId");
        displayLore = List.copyOf(displayLore);
    }

    public WarpCategory withDisplayName(String value) {
        Objects.requireNonNull(value, "value");
        return new WarpCategory(id, value, displayMaterial, displayLore, slot, parentCategoryId);
    }

    public WarpCategory withDisplayMaterial(Optional<String> value) {
        Objects.requireNonNull(value, "value");
        return new WarpCategory(id, displayName, value, displayLore, slot, parentCategoryId);
    }

    public WarpCategory withDisplayLore(List<String> value) {
        Objects.requireNonNull(value, "value");
        return new WarpCategory(id, displayName, displayMaterial, value, slot, parentCategoryId);
    }

    public WarpCategory withSlot(int value) {
        return new WarpCategory(id, displayName, displayMaterial, displayLore, value, parentCategoryId);
    }

    public WarpCategory withParentCategoryId(Optional<String> value) {
        Objects.requireNonNull(value, "value");
        return new WarpCategory(id, displayName, displayMaterial, displayLore, slot, value);
    }
}
