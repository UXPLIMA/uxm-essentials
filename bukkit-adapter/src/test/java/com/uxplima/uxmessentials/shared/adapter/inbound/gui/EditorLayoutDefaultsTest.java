package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.bukkit.Material;

import com.uxplima.uxmlib.menu.EntityEditorLayout;
import org.junit.jupiter.api.Test;

/** An editor with no conf of its own still draws the back button every other editor draws. */
class EditorLayoutDefaultsTest {

    @Test
    void anEditorWithoutADeleteButtonGoesBackWithAFeather() {
        EntityEditorLayout layout = EditorLayoutDefaults.backOnly(List.of(11, 15), 22);

        assertThat(layout.backIcon()).isEqualTo(Material.FEATHER);
        assertThat(layout.deleteSlot()).isEmpty();
    }

    @Test
    void anEditorWithADeleteButtonGoesBackWithAFeatherAndDeletesWithABarrier() {
        EntityEditorLayout layout = EditorLayoutDefaults.withDelete(List.of(10, 12), 22, 26);

        assertThat(layout.backIcon()).isEqualTo(Material.FEATHER);
        assertThat(layout.deleteIcon()).isEqualTo(Material.BARRIER);
        assertThat(layout.deleteSlot()).hasValue(26);
    }
}
