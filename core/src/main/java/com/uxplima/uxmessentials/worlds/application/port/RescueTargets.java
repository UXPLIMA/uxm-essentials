package com.uxplima.uxmessentials.worlds.application.port;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;

public interface RescueTargets {

    Optional<Position> spawn(WorldRef world);

    Optional<Position> warp(String name);
}
