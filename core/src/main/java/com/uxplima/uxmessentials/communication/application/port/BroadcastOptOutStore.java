package com.uxplima.uxmessentials.communication.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface BroadcastOptOutStore {

    boolean receivesBroadcasts(PlayerRef who);

    boolean toggle(PlayerRef who);

    default boolean ready(PlayerRef who) {
        return true;
    }

    void forget(PlayerRef who);
}
