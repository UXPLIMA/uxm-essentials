package com.uxplima.uxmessentials.ranks.domain;

import java.util.Objects;

public record RankStanding(Rank rank, Prestige prestige) {

    public RankStanding {
        Objects.requireNonNull(rank, "rank");
        Objects.requireNonNull(prestige, "prestige");
    }
}
