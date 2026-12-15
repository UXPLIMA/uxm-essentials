package com.uxplima.uxmessentials.shared.application.hop.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface HopConnector {

    boolean isAvailable();

    void connect(PlayerRef player, String server);
}
