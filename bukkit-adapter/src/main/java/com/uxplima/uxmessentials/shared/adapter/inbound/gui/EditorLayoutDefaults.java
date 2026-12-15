package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.List;
import java.util.OptionalInt;

import org.bukkit.Material;

import com.uxplima.uxmlib.menu.EntityEditorLayout;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EditorLayoutDefaults {

    private static final int ROWS = 3;

    private EditorLayoutDefaults() {}

    public static EntityEditorLayout backOnly(List<Integer> propertySlots, int backSlot) {
        return layout(propertySlots, backSlot, OptionalInt.empty());
    }

    public static EntityEditorLayout withDelete(List<Integer> propertySlots, int backSlot, int deleteSlot) {
        return layout(propertySlots, backSlot, OptionalInt.of(deleteSlot));
    }

    private static EntityEditorLayout layout(List<Integer> propertySlots, int backSlot, OptionalInt deleteSlot) {
        return new EntityEditorLayout(
                ROWS,
                propertySlots,
                backSlot,
                deleteSlot,
                Material.FEATHER,
                Material.BARRIER,
                Material.GRAY_STAINED_GLASS_PANE);
    }
}
