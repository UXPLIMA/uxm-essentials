package com.uxplima.uxmessentials.playerstate.application.port;

import java.time.Duration;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public interface PlayerInfo {

    Optional<Position> positionOf(PlayerRef who);

    Optional<Integer> pingOf(PlayerRef who);

    Optional<Duration> playtimeOf(PlayerRef who);
}
