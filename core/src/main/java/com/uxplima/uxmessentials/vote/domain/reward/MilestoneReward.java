package com.uxplima.uxmessentials.vote.domain.reward;

import java.util.Objects;
import java.util.OptionalLong;

public record MilestoneReward(OptionalLong at, OptionalLong every, RewardSpec reward) {

    public MilestoneReward {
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

    public boolean matches(long alltime) {
        return at.isPresent() ? alltime == at.getAsLong() : alltime > 0 && alltime % every.getAsLong() == 0;
    }
}
