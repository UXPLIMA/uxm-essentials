package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record GuiLayout(
        int rows, Material fallbackIcon, Material navIcon, int prevSlot, int nextSlot, List<Integer> contentSlots) {

    public GuiLayout {
        if (rows < 1 || rows > 6) {
            throw new IllegalArgumentException("rows must be 1..6, was " + rows);
        }
        Objects.requireNonNull(fallbackIcon, "fallbackIcon");
        Objects.requireNonNull(navIcon, "navIcon");
        if (prevSlot < 0) {
            throw new IllegalArgumentException("prevSlot must be >= 0, was " + prevSlot);
        }
        if (nextSlot < 0) {
            throw new IllegalArgumentException("nextSlot must be >= 0, was " + nextSlot);
        }
        Objects.requireNonNull(contentSlots, "contentSlots");
        contentSlots = List.copyOf(contentSlots);
    }

    /**
     * A paginated-menu default carrying today's hardcoded presentation, used when no conf is present so a
     * missing file reproduces the prior behaviour byte-for-byte. The nav buttons are arrows in the reserved
     * bottom row and the content slots fall through to uxmLib's default.
     */
    public static GuiLayout paginatedDefault(Material fallbackIcon) {
        return new GuiLayout(6, fallbackIcon, Material.ARROW, 48, 50, List.of());
    }

    public static GuiLayout storageDefault(int rows) {
        return new GuiLayout(rows, Material.CHEST, Material.ARROW, 0, 1, List.of());
    }

    public Optional<List<Integer>> explicitContentSlots() {
        return contentSlots.isEmpty() ? Optional.empty() : Optional.of(contentSlots);
    }
}
