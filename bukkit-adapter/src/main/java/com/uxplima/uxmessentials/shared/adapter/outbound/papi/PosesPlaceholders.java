package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PosesPlaceholders {

    boolean sitting(PlayerRef who);

    boolean posing(PlayerRef who);

    String pose(PlayerRef who);

    boolean allowsSitting(PlayerRef who);
}
