package com.uxplima.uxmessentials.teleport.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ArrivalGrace {

    ArrivalGrace NONE = who -> {};

    void applyOnArrival(PlayerRef who);
}
