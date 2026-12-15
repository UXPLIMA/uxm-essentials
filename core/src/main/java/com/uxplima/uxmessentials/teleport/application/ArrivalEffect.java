package com.uxplima.uxmessentials.teleport.application;

import java.util.Objects;

public record ArrivalEffect(
        boolean enabled,
        String sound,
        double soundVolume,
        double soundPitch,
        String particle,
        int particleCount,
        double particleSpread) {

    public static final ArrivalEffect NONE = new ArrivalEffect(false, "", 1.0, 1.0, "", 0, 0.0);

    public ArrivalEffect {
        Objects.requireNonNull(sound, "sound");
        Objects.requireNonNull(particle, "particle");
    }

    public boolean hasSound() {
        return enabled && !sound.isBlank();
    }

    public boolean hasParticle() {
        return enabled && !particle.isBlank();
    }
}
