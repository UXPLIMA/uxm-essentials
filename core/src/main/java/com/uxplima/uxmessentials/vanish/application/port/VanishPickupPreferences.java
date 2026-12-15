package com.uxplima.uxmessentials.vanish.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface VanishPickupPreferences {

    boolean picksUp(PlayerRef who);

    boolean toggle(PlayerRef who);
}
