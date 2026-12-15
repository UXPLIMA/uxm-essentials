package com.uxplima.uxmessentials.teleport.application.port;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.Position;

@FunctionalInterface
public interface WarpRespawnLocator {

    Optional<Position> respawnWarp(String name);
}
