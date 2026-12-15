package com.uxplima.uxmessentials.vote.application;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.vote.domain.PartyResetSchedule;
import com.uxplima.uxmessentials.vote.domain.reward.RewardSpec;

public record PartyConfig(
        RewardSpec reward,
        int baseThreshold,
        boolean onlyVoters,
        int escalateBy,
        PartyResetSchedule resetSchedule,
        List<Integer> announceAt,
        boolean networkRewards) {

    public PartyConfig {
        Objects.requireNonNull(reward, "reward");
        Objects.requireNonNull(resetSchedule, "resetSchedule");
        Objects.requireNonNull(announceAt, "announceAt");
        if (baseThreshold < 1) {
            throw new IllegalArgumentException("baseThreshold must be at least one: " + baseThreshold);
        }
        if (escalateBy < 0) {
            throw new IllegalArgumentException("escalateBy must not be negative: " + escalateBy);
        }
        announceAt = List.copyOf(announceAt);
    }
}
