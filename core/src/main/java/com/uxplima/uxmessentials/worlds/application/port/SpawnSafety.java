package com.uxplima.uxmessentials.worlds.application.port;

import com.uxplima.uxmessentials.shared.domain.Position;

@FunctionalInterface
public interface SpawnSafety {

    boolean isSafe(Position position);
}
