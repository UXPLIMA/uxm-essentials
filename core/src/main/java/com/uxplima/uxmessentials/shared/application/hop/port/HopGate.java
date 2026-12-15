package com.uxplima.uxmessentials.shared.application.hop.port;

import com.uxplima.uxmessentials.shared.application.hop.HopDeparture;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface HopGate {

    HopGate OPEN = (who, departure) -> true;

    boolean admits(PlayerRef who, HopDeparture departure);
}
