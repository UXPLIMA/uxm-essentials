package com.uxplima.uxmessentials.playerstate.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ClearInventoryPreferences {

    boolean confirmEnabled(PlayerRef who);

    boolean toggleConfirm(PlayerRef who);
}
