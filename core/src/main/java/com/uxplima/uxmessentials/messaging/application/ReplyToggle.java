package com.uxplima.uxmessentials.messaging.application;

import java.util.Objects;

import com.uxplima.uxmessentials.messaging.application.port.ReplyRoutingStore;
import com.uxplima.uxmessentials.messaging.domain.MessagingMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;

public final class ReplyToggle {

    private final ReplyRoutingStore replies;
    private final Notifier notifier;

    public ReplyToggle(ReplyRoutingStore replies, Notifier notifier) {
        this.replies = Objects.requireNonNull(replies, "replies");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public boolean toggle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        if (!replies.ready(who)) {
            notifier.send(who, SharedMessageKey.COMMAND_ERROR);
            return replies.acceptsReplies(who);
        }
        boolean acceptsNow = replies.toggle(who);
        notifier.send(who, acceptsNow ? MessagingMessageKey.REPLY_TOGGLE_ON : MessagingMessageKey.REPLY_TOGGLE_OFF);
        return acceptsNow;
    }
}
