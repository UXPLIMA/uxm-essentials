package com.uxplima.uxmessentials.economy.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PayPreferences {

    boolean acceptsPay(PlayerRef target);

    boolean toggle(PlayerRef who);
}
