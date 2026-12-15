package com.uxplima.uxmessentials.ranks.domain;

import java.util.Objects;

public record PlayerRank(RankId rankId, Prestige prestige) {

    public PlayerRank {
        Objects.requireNonNull(rankId, "rankId");
        Objects.requireNonNull(prestige, "prestige");
    }
}
