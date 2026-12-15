package com.uxplima.uxmessentials.api.view;

import java.util.Objects;
import java.util.Optional;

public record UxmRankStanding(UxmRank rank, Optional<UxmRank> next, int prestige) {

    public UxmRankStanding {
        Objects.requireNonNull(rank, "rank");
        Objects.requireNonNull(next, "next");
        if (prestige < 0) {
            throw new IllegalArgumentException("a prestige level is never negative: " + prestige);
        }
    }

    public boolean atTop() {
        return next.isEmpty();
    }
}
