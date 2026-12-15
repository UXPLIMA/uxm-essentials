package com.uxplima.uxmessentials.teleport.application;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.domain.RespawnChain;
import com.uxplima.uxmessentials.teleport.domain.RespawnStep;

public final class ResolveRespawn {

    private final TeleportSettings settings;

    public ResolveRespawn(TeleportSettings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public Optional<Position> resolve(WorldRef deathWorld, StepResolver resolver) {
        Objects.requireNonNull(deathWorld, "deathWorld");
        Objects.requireNonNull(resolver, "resolver");
        RespawnChain chain = settings.respawnChain(deathWorld);
        Function<RespawnStep, Optional<Position>> fn = step -> resolver.resolve(deathWorld, step);
        return chain.resolve(fn);
    }

    @FunctionalInterface
    public interface StepResolver {

        Optional<Position> resolve(WorldRef deathWorld, RespawnStep step);
    }
}
