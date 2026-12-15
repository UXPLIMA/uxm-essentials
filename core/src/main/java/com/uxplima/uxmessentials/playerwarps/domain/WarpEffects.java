package com.uxplima.uxmessentials.playerwarps.domain;

import java.util.Objects;
import java.util.Optional;

public record WarpEffects(
        Optional<String> departureSound,
        Optional<String> arrivalSound,
        Optional<String> departureParticle,
        Optional<String> arrivalParticle) {

    public WarpEffects {
        Objects.requireNonNull(departureSound, "departureSound");
        Objects.requireNonNull(arrivalSound, "arrivalSound");
        Objects.requireNonNull(departureParticle, "departureParticle");
        Objects.requireNonNull(arrivalParticle, "arrivalParticle");
    }

    public static WarpEffects none() {
        return new WarpEffects(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
    }
}
