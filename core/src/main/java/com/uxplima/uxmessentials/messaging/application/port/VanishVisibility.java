package com.uxplima.uxmessentials.messaging.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface VanishVisibility {

    VanishVisibility ALWAYS_VISIBLE = (viewer, target) -> false;

    boolean isHiddenFrom(PlayerRef viewer, PlayerRef target);

    default int seeLevel(PlayerRef viewer) {
        return 0;
    }

    default boolean isHiddenHereFrom(PlayerRef viewer, int viewerSeeLevel, PlayerRef target) {
        return false;
    }
}
