package com.uxplima.uxmessentials.economy.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface BaltopExemption {

    boolean isExempt(PlayerRef owner);
}
