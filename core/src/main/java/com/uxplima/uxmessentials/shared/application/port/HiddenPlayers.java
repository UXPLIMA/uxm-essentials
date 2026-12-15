package com.uxplima.uxmessentials.shared.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

@FunctionalInterface
public interface HiddenPlayers {

    HiddenPlayers NONE = (target, viewer) -> false;

    boolean hides(PlayerRef target, PlayerRef viewer);
}
