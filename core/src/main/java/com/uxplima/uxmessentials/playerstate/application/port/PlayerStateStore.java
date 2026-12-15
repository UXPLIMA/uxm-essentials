package com.uxplima.uxmessentials.playerstate.application.port;

import java.util.function.UnaryOperator;

import com.uxplima.uxmessentials.playerstate.domain.PlayerStateSnapshot;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PlayerStateStore {

    PlayerStateSnapshot current(PlayerRef who);

    PlayerStateSnapshot update(PlayerRef who, UnaryOperator<PlayerStateSnapshot> mutator);

    void forget(PlayerRef who);
}
