package com.uxplima.uxmessentials.playerstate.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface AfkStatus {

    boolean isAfk(PlayerRef who);

    AfkStatus NEVER = who -> false;
}
