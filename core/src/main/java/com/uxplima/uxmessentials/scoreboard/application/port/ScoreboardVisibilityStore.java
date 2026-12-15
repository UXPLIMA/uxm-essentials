package com.uxplima.uxmessentials.scoreboard.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ScoreboardVisibilityStore {

    boolean hidden(PlayerRef who);

    boolean toggle(PlayerRef who);

    void forget(PlayerRef who);
}
