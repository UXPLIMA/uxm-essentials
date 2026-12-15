package com.uxplima.uxmessentials.poses.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface Snores {

    void startSnoring(PlayerRef who);

    void stopSnoring(PlayerRef who);
}
