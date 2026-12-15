package com.uxplima.uxmessentials.ranks.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.ranks.domain.Rank;

public record RankupResult(Status status, Optional<Rank> newRank) {

    public enum Status {
        RANKED_UP,

        ALREADY_MAX,

        REQUIREMENTS_NOT_MET,

        CANNOT_AFFORD,

        BUSY,

        FAILED
    }

    public RankupResult {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(newRank, "newRank");
        if ((status == Status.RANKED_UP) != newRank.isPresent()) {
            throw new IllegalArgumentException("newRank is present exactly when the status is RANKED_UP");
        }
    }

    public static RankupResult rankedUp(Rank newRank) {
        return new RankupResult(Status.RANKED_UP, Optional.of(newRank));
    }

    public static RankupResult alreadyMax() {
        return new RankupResult(Status.ALREADY_MAX, Optional.empty());
    }

    public static RankupResult requirementsNotMet() {
        return new RankupResult(Status.REQUIREMENTS_NOT_MET, Optional.empty());
    }

    public static RankupResult cannotAfford() {
        return new RankupResult(Status.CANNOT_AFFORD, Optional.empty());
    }

    public static RankupResult busy() {
        return new RankupResult(Status.BUSY, Optional.empty());
    }

    public static RankupResult failed() {
        return new RankupResult(Status.FAILED, Optional.empty());
    }
}
