package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.Material;
import org.bukkit.entity.Player;

import com.uxplima.uxmlib.menu.property.EditableProperty;
import com.uxplima.uxmlib.menu.property.PropertyClick;
import org.junit.jupiter.api.Test;

class StateIconTest {

    @Test
    void theIconFollowsTheSetting() {
        AtomicBoolean on = new AtomicBoolean(false);
        EditableProperty setting = StateIcon.of(new Setting(), on::get, Material.LIME_DYE, Material.GRAY_DYE);

        assertThat(setting.icon()).isEqualTo(Material.GRAY_DYE);

        on.set(true);

        assertThat(setting.icon()).isEqualTo(Material.LIME_DYE);
    }

    @Test
    void everythingElseIsTheSettingsOwn() {
        EditableProperty setting = StateIcon.of(new Setting(), () -> true, Material.LIME_DYE, Material.GRAY_DYE);

        assertThat(setting.label()).isEqualTo("teleport.gui.settings.auto-accept");
        assertThat(setting.action()).isEqualTo("action");
    }

    private static final class Setting implements EditableProperty {
        @Override
        public String label() {
            return "teleport.gui.settings.auto-accept";
        }

        @Override
        public String valueLore(Player viewer) {
            return "on";
        }

        @Override
        public String action() {
            return "action";
        }

        @Override
        public Material icon() {
            return Material.LIME_DYE;
        }

        @Override
        public void onClick(PropertyClick click) {}
    }
}
