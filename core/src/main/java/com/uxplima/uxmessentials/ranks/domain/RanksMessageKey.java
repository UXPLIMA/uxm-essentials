package com.uxplima.uxmessentials.ranks.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum RanksMessageKey implements MessageKey {
    RANKS_CURRENT("ranks.current"),

    RANKS_RANKUP_SUCCESS("ranks.rankup-success"),
    RANKS_RANKUP_MAX("ranks.rankup-max"),
    RANKS_RANKUP_REQUIREMENTS("ranks.rankup-requirements"),
    RANKS_RANKUP_COST("ranks.rankup-cost"),
    RANKS_RANKUP_BUSY("ranks.rankup-busy"),
    RANKS_RANKUP_FAILED("ranks.rankup-failed"),

    RANKS_SETRANK_SUCCESS("ranks.setrank-success"),
    RANKS_SETRANK_UNKNOWN_RANK("ranks.setrank-unknown-rank"),

    RANKS_PRESTIGE_SUCCESS("ranks.prestige-success"),
    RANKS_PRESTIGE_NOT_MAX_RANK("ranks.prestige-not-max-rank"),
    RANKS_PRESTIGE_MAX("ranks.prestige-max"),
    RANKS_PRESTIGE_REQUIREMENTS("ranks.prestige-requirements"),
    RANKS_PRESTIGE_COST("ranks.prestige-cost"),
    RANKS_PRESTIGE_FAILED("ranks.prestige-failed"),

    RANKS_GUI_TITLE("ranks.gui-title"),
    RANKS_GUI_CURRENT_NAME("ranks.gui-current-name"),
    RANKS_GUI_CURRENT_LORE("ranks.gui-current-lore"),
    RANKS_GUI_NEXT_NAME("ranks.gui-next-name"),
    RANKS_GUI_NEXT_LORE("ranks.gui-next-lore"),
    RANKS_GUI_RANKUP_NAME("ranks.gui-rankup-name"),
    RANKS_GUI_RANKUP_LORE("ranks.gui-rankup-lore"),
    RANKS_GUI_CLOSE("ranks.gui-close"),
    RANKS_GUI_MAX("ranks.gui-max"),
    RANKS_GUI_REQUIREMENT_MONEY("ranks.gui-requirement.money"),
    RANKS_GUI_REQUIREMENT_PLAYTIME("ranks.gui-requirement.playtime"),
    RANKS_GUI_REQUIREMENT_PLAYTIME_ACTIVE("ranks.gui-requirement.playtime-active"),
    RANKS_GUI_REQUIREMENT_PERMISSION("ranks.gui-requirement.permission"),
    RANKS_GUI_REQUIREMENT_PREVIOUS_RANK("ranks.gui-requirement.previous-rank"),
    RANKS_GUI_REQUIREMENT_PLACEHOLDER("ranks.gui-requirement.placeholder"),
    RANKS_GUI_REQUIREMENT_ITEM("ranks.gui-requirement.item");

    private final String key;

    RanksMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
