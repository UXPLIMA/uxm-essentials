package com.uxplima.uxmessentials.bossbar.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface BossBarVisibilityStore {

    boolean hidden(PlayerRef who);

    void setHidden(PlayerRef who, boolean hidden);
}
