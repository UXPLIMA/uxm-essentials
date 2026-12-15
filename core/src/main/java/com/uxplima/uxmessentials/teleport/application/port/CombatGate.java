package com.uxplima.uxmessentials.teleport.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface CombatGate {

    CombatGate NEVER = who -> false;

    boolean isTagged(PlayerRef who);
}
