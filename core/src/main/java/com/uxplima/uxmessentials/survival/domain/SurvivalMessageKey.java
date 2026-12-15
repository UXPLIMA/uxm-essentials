package com.uxplima.uxmessentials.survival.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum SurvivalMessageKey implements MessageKey {
    SURVIVAL_TREEFELLER_ENABLED("survival.treefeller-enabled"),
    SURVIVAL_TREEFELLER_DISABLED("survival.treefeller-disabled"),

    SURVIVAL_VEINMINER_ENABLED("survival.veinminer-enabled"),
    SURVIVAL_VEINMINER_DISABLED("survival.veinminer-disabled"),

    SURVIVAL_FARMPROTECT_ENABLED("survival.farmprotect-enabled"),
    SURVIVAL_FARMPROTECT_DISABLED("survival.farmprotect-disabled"),

    SURVIVAL_AUTOPICKUP_ENABLED("survival.autopickup-enabled"),
    SURVIVAL_AUTOPICKUP_DISABLED("survival.autopickup-disabled"),

    SURVIVAL_AUTOSMELT_ENABLED("survival.autosmelt-enabled"),
    SURVIVAL_AUTOSMELT_DISABLED("survival.autosmelt-disabled"),

    SURVIVAL_AUTOSELL_ENABLED("survival.autosell-enabled"),
    SURVIVAL_AUTOSELL_DISABLED("survival.autosell-disabled"),

    SURVIVAL_AUTOSELL_SOLD("survival.autosell-sold"),
    SURVIVAL_AUTOSELL_SOLD_BAR("survival.autosell-sold-bar"),
    SURVIVAL_AUTOSELL_SOLD_ENTRY("survival.autosell-sold-entry"),
    SURVIVAL_AUTOSELL_SOLD_SEPARATOR("survival.autosell-sold-separator"),

    SURVIVAL_AUTOTOOL_ENABLED("survival.autotool-enabled"),
    SURVIVAL_AUTOTOOL_DISABLED("survival.autotool-disabled"),

    SURVIVAL_GUI_TITLE("survival.gui.title"),
    SURVIVAL_GUI_VALUE_ON("survival.gui.value-on"),
    SURVIVAL_GUI_VALUE_OFF("survival.gui.value-off"),
    SURVIVAL_GUI_TREEFELLER("survival.gui.treefeller"),
    SURVIVAL_GUI_TREEFELLER_LORE("survival.gui.treefeller-lore"),
    SURVIVAL_GUI_VEINMINER("survival.gui.veinminer"),
    SURVIVAL_GUI_VEINMINER_LORE("survival.gui.veinminer-lore"),
    SURVIVAL_GUI_FARMPROTECT("survival.gui.farmprotect"),
    SURVIVAL_GUI_FARMPROTECT_LORE("survival.gui.farmprotect-lore"),
    SURVIVAL_GUI_AUTOPICKUP("survival.gui.autopickup"),
    SURVIVAL_GUI_AUTOPICKUP_LORE("survival.gui.autopickup-lore"),
    SURVIVAL_GUI_AUTOSMELT("survival.gui.autosmelt"),
    SURVIVAL_GUI_AUTOSMELT_LORE("survival.gui.autosmelt-lore"),
    SURVIVAL_GUI_AUTOSELL("survival.gui.autosell"),
    SURVIVAL_GUI_AUTOSELL_LORE("survival.gui.autosell-lore"),
    SURVIVAL_GUI_AUTOTOOL("survival.gui.autotool"),
    SURVIVAL_GUI_AUTOTOOL_LORE("survival.gui.autotool-lore");

    private final String key;

    SurvivalMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
