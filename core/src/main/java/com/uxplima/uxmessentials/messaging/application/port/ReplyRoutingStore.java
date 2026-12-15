package com.uxplima.uxmessentials.messaging.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ReplyRoutingStore {

    boolean acceptsReplies(PlayerRef who);

    boolean toggle(PlayerRef who);

    default boolean ready(PlayerRef who) {
        return true;
    }
}
