package com.uxplima.uxmessentials.playerstate.application;

import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.port.ClearInventoryPreferences;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ToggleClearInventoryConfirm {

    private final ClearInventoryPreferences preferences;
    private final Notifier notifier;

    public ToggleClearInventoryConfirm(ClearInventoryPreferences preferences, Notifier notifier) {
        this.preferences = Objects.requireNonNull(preferences, "preferences");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void toggle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        boolean nowOn = preferences.toggleConfirm(who);
        notifier.send(who, nowOn ? PlayerstateMessageKey.CLEAR_CONFIRM_ON : PlayerstateMessageKey.CLEAR_CONFIRM_OFF);
    }
}
