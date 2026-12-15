package com.uxplima.uxmessentials.ranks.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.ranks.domain.Prestige;

public record PrestigeResult(Status status, Optional<Prestige> newPrestige, double rewardMultiplier) {

    public enum Status {
        PRESTIGED,

        NOT_AT_TOP,

        MAX_LEVEL,

        REQUIREMENTS_NOT_MET,

        CANNOT_AFFORD,

        BUSY,

        FAILED
    }

    public PrestigeResult {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(newPrestige, "newPrestige");
        if ((status == Status.PRESTIGED) != newPrestige.isPresent()) {
            throw new IllegalArgumentException("newPrestige is present exactly when the status is PRESTIGED");
        }
    }

    public static PrestigeResult prestiged(Prestige newPrestige, double rewardMultiplier) {
        return new PrestigeResult(Status.PRESTIGED, Optional.of(newPrestige), rewardMultiplier);
    }

    public static PrestigeResult notAtTop() {
        return new PrestigeResult(Status.NOT_AT_TOP, Optional.empty(), 1.0);
    }

    public static PrestigeResult maxLevel() {
        return new PrestigeResult(Status.MAX_LEVEL, Optional.empty(), 1.0);
    }

    public static PrestigeResult requirementsNotMet() {
        return new PrestigeResult(Status.REQUIREMENTS_NOT_MET, Optional.empty(), 1.0);
    }

    public static PrestigeResult cannotAfford() {
        return new PrestigeResult(Status.CANNOT_AFFORD, Optional.empty(), 1.0);
    }

    public static PrestigeResult busy() {
        return new PrestigeResult(Status.BUSY, Optional.empty(), 1.0);
    }

    public static PrestigeResult failed() {
        return new PrestigeResult(Status.FAILED, Optional.empty(), 1.0);
    }

    public int newLevel() {
        return newPrestige.map(Prestige::level).orElse(0);
    }
}
