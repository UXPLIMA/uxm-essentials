package com.uxplima.uxmessentials.moderation.adapter.inbound.gui;

import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public enum PunishmentKind {
    BAN(ModerationMessageKey.MOD_GUI_KIND_BAN),
    MUTE(ModerationMessageKey.MOD_GUI_KIND_MUTE),
    JAIL(ModerationMessageKey.MOD_GUI_KIND_JAIL);

    private final ModerationMessageKey label;

    PunishmentKind(ModerationMessageKey label) {
        this.label = label;
    }

    public ModerationMessageKey label() {
        return label;
    }
}
