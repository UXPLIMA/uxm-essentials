package com.uxplima.uxmessentials.scoreboard.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum ScoreboardMessageKey implements MessageKey {
    SCOREBOARD_SHOWN("scoreboard.shown"),
    SCOREBOARD_HIDDEN("scoreboard.hidden"),
    SCOREBOARD_PLAYERS_ONLY("scoreboard.players-only"),

    GUI_TITLE("scoreboard.gui.title"),
    GUI_VISIBILITY("scoreboard.gui.visibility"),
    GUI_VISIBILITY_LORE("scoreboard.gui.visibility-lore"),
    GUI_VALUE_SHOWN("scoreboard.gui.value-shown"),
    GUI_VALUE_HIDDEN("scoreboard.gui.value-hidden");

    private final String key;

    ScoreboardMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
