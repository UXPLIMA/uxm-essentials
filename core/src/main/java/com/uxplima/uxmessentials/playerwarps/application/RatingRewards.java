package com.uxplima.uxmessentials.playerwarps.application;

import java.util.Objects;

import com.uxplima.uxmessentials.playerwarps.application.port.RatingRewardGranter;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpRatingRewardStore;

public record RatingRewards(WarpRatingRewardStore store, RatingRewardGranter granter, RatingRewardConfig config) {

    public RatingRewards {
        Objects.requireNonNull(store, "store");
        Objects.requireNonNull(granter, "granter");
        Objects.requireNonNull(config, "config");
    }
}
