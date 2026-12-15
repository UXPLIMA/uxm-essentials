package com.uxplima.uxmessentials.teleport.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface JailGate {

    JailGate NEVER = who -> false;

    boolean isJailed(PlayerRef who);

    default boolean isFrozen(PlayerRef who) {
        return false;
    }
}
