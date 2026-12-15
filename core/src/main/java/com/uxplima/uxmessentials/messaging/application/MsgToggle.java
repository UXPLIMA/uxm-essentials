package com.uxplima.uxmessentials.messaging.application;

import java.util.Objects;

import com.uxplima.uxmessentials.messaging.application.port.MessageToggleStore;
import com.uxplima.uxmessentials.messaging.domain.MessagingMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;

public final class MsgToggle {

    private final MessageToggleStore toggles;
    private final Notifier notifier;

    public MsgToggle(MessageToggleStore toggles, Notifier notifier) {
        this.toggles = Objects.requireNonNull(toggles, "toggles");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public boolean toggle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        if (!toggles.ready(who)) {
            notifier.send(who, SharedMessageKey.COMMAND_ERROR);
            return toggles.acceptsMessages(who);
        }
        boolean acceptsNow = toggles.toggle(who);
        notifier.send(who, acceptsNow ? MessagingMessageKey.MSG_TOGGLE_ON : MessagingMessageKey.MSG_TOGGLE_OFF);
        return acceptsNow;
    }
}
