package com.uxplima.uxmessentials.vote.domain.reward;

import java.util.Objects;
import java.util.OptionalLong;

public record StreakReward(OptionalLong at, OptionalLong every, RewardSpec reward) {

    public StreakReward {
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(every, "every");
        Objects.requireNonNull(reward, "reward");
        if (at.isPresent() == every.isPresent()) {
            throw new IllegalArgumentException("exactly one of at/every must be present");
        }
        if (at.isPresent() && at.getAsLong() <= 0) {
            throw new IllegalArgumentException("at must be positive: " + at.getAsLong());
        }
        if (every.isPresent() && every.getAsLong() <= 0) {
            throw new IllegalArgumentException("every must be positive: " + every.getAsLong());
        }
    }

    public boolean matches(long streak) {
        return at.isPresent() ? streak == at.getAsLong() : streak > 0 && streak % every.getAsLong() == 0;
    }
}
