package com.uxplima.uxmessentials.homes.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;

import org.bukkit.Material;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record HomeListLayout(
        int rows,
        List<Integer> homeSlots,
        Material fallbackIcon,
        Material emptyIcon,
        Material filler,
        int prevSlot,
        int nextSlot,
        int pageInfoSlot) {

    public HomeListLayout {
        if (rows < 1 || rows > 6) {
            throw new IllegalArgumentException("rows must be 1..6, was " + rows);
        }
        Objects.requireNonNull(homeSlots, "homeSlots");
        if (homeSlots.isEmpty()) {
            throw new IllegalArgumentException("homeSlots must not be empty");
        }
        homeSlots = List.copyOf(homeSlots);
        Objects.requireNonNull(fallbackIcon, "fallbackIcon");
        Objects.requireNonNull(emptyIcon, "emptyIcon");
        Objects.requireNonNull(filler, "filler");
    }

    public static HomeListLayout codeDefault() {
        return new HomeListLayout(
                3,
                List.of(10, 11, 12, 13, 14, 15, 16),
                Material.RED_BED,
                Material.GRAY_BED,
                Material.GRAY_STAINED_GLASS_PANE,
                18,
                26,
                22);
    }

    public int pageSize() {
        return homeSlots.size();
    }
}
