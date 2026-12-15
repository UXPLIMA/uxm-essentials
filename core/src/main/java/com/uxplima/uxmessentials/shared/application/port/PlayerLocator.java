package com.uxplima.uxmessentials.shared.application.port;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public interface PlayerLocator {

    Optional<Position> locate(PlayerRef who);
}
