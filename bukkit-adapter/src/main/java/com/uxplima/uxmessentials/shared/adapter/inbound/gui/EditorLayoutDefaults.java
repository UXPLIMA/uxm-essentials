package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.List;
import java.util.OptionalInt;

import org.bukkit.Material;

import com.uxplima.uxmlib.menu.EntityEditorLayout;
import org.jspecify.annotations.NullMarked;

/**
 * The layout an editor falls back to when its conf is missing: three rows, a feather back button, a barrier delete
 * button and a grey pane filler, the same icons every shipped editor conf names.
 *
 * <p>uxmLib's own {@link EntityEditorLayout#codeDefault} and {@link EntityEditorLayout#withDelete} draw the back
 * button as an arrow, which in a UXM menu means the previous or next page. An editor with no conf of its own (the
 * announcer settings, the custom menu overview, the playtime panel) then showed an arrow where every other editor
 * shows a feather.
 */
@NullMarked
public final class EditorLayoutDefaults {

    private static final int ROWS = 3;

    private EditorLayoutDefaults() {}

    /** A three-row editor with a back button at {@code backSlot} and no delete button. */
    public static EntityEditorLayout backOnly(List<Integer> propertySlots, int backSlot) {
        return layout(propertySlots, backSlot, OptionalInt.empty());
    }

    /** A three-row editor with a back button at {@code backSlot} and a delete button at {@code deleteSlot}. */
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
