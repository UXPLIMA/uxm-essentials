package com.uxplima.uxmessentials.vote.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface BroadcastVisibility {

    boolean receivesBroadcasts(PlayerRef who);

    boolean toggle(PlayerRef who);
}
