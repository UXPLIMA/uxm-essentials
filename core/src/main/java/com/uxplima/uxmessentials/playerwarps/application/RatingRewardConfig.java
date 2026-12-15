package com.uxplima.uxmessentials.playerwarps.application;

import java.util.Objects;

import com.uxplima.uxmessentials.playerwarps.domain.RewardSpec;

public record RatingRewardConfig(boolean enabled, RewardSpec raterReward, RewardSpec ownerReward) {

    public RatingRewardConfig {
        Objects.requireNonNull(raterReward, "raterReward");
        Objects.requireNonNull(ownerReward, "ownerReward");
    }

    public static RatingRewardConfig disabled() {
        return new RatingRewardConfig(false, RewardSpec.none(), RewardSpec.none());
    }
}
