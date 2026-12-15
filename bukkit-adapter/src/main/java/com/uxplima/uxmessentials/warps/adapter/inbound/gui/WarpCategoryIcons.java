package com.uxplima.uxmessentials.warps.adapter.inbound.gui;

import java.util.Locale;

import org.bukkit.Material;

import com.uxplima.uxmessentials.warps.domain.WarpCategory;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class WarpCategoryIcons {

    private static final Material DEFAULT = Material.BOOK;

    private WarpCategoryIcons() {}

    static Material material(WarpCategory category) {
        if (category.displayMaterial().isEmpty()) {
            return DEFAULT;
        }
        try {
            Material parsed = Material.valueOf(category.displayMaterial().get().toUpperCase(Locale.ROOT));
            return parsed.isAir() ? DEFAULT : parsed;
        } catch (IllegalArgumentException absent) {
            return DEFAULT;
        }
    }
}
