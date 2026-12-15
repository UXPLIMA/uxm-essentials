package com.uxplima.uxmessentials.poses.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PlayerSitPreferences {

    boolean allowsSitting(PlayerRef who);

    boolean toggle(PlayerRef who);
}
