package com.uxplima.uxmessentials.shared.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ClientProtocol {

    int UNKNOWN = -1;

    ClientProtocol UNAVAILABLE = who -> UNKNOWN;

    int protocolVersion(PlayerRef who);
}
