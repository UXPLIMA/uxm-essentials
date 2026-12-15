package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface CommunicationPlaceholders {

    boolean chatEnabled();

    boolean receivesBroadcasts(PlayerRef who);

    default String prefix(PlayerRef who, PlayerRef reader) {
        return "";
    }

    default String suffix(PlayerRef who, PlayerRef reader) {
        return "";
    }
}
