package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import org.bukkit.Material;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record EntityListLayout(
        GuiLayout base,
        Material filler,
        OptionalInt createSlot,
        Material createIcon,
        OptionalInt actionSlot,
        Material actionIcon) {

    private static final Material DEFAULT_ACTION_ICON = Material.COMPARATOR;

    public EntityListLayout {
        Objects.requireNonNull(base, "base");
        Objects.requireNonNull(filler, "filler");
        Objects.requireNonNull(createSlot, "createSlot");
        Objects.requireNonNull(createIcon, "createIcon");
        Objects.requireNonNull(actionSlot, "actionSlot");
        Objects.requireNonNull(actionIcon, "actionIcon");
        int slots = base.rows() * 9;
        if (createSlot.isPresent() && (createSlot.getAsInt() < 0 || createSlot.getAsInt() >= slots)) {
            throw new IllegalArgumentException("createSlot out of range: " + createSlot.getAsInt());
        }
        if (actionSlot.isPresent() && (actionSlot.getAsInt() < 0 || actionSlot.getAsInt() >= slots)) {
            throw new IllegalArgumentException("actionSlot out of range: " + actionSlot.getAsInt());
        }
    }

    public EntityListLayout(GuiLayout base, Material filler, OptionalInt createSlot, Material createIcon) {
        this(base, filler, createSlot, createIcon, OptionalInt.empty(), DEFAULT_ACTION_ICON);
    }

    public EntityListLayout withAction(int slot, Material icon) {
        Objects.requireNonNull(icon, "icon");
        return new EntityListLayout(base, filler, createSlot, createIcon, OptionalInt.of(slot), icon);
    }

    public int rows() {
        return base.rows();
    }

    public Optional<List<Integer>> explicitContentSlots() {
        return base.explicitContentSlots();
    }

    public static EntityListLayout paginatedDefault(Material fallbackIcon) {
        return new EntityListLayout(
                GuiLayout.paginatedDefault(fallbackIcon),
                Material.GRAY_STAINED_GLASS_PANE,
                OptionalInt.empty(),
                Material.LIME_DYE);
    }

    public static EntityListLayout withCreate(Material fallbackIcon, int createSlot, Material createIcon) {
        return new EntityListLayout(
                GuiLayout.paginatedDefault(fallbackIcon),
                Material.GRAY_STAINED_GLASS_PANE,
                OptionalInt.of(createSlot),
                createIcon);
    }
}
