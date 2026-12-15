package com.uxplima.uxmessentials.vote.application;

import java.util.Objects;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.domain.VoteTally;

public record RewardContext(
        PlayerRef voter,
        boolean online,
        String worldName,
        String service,
        VoteTally totalsAfter,
        boolean streakAdvanced,
        Predicate<String> hasPermission,
        IntPredicate rollPasses) {

    public RewardContext {
        Objects.requireNonNull(voter, "voter");
        Objects.requireNonNull(worldName, "worldName");
        Objects.requireNonNull(service, "service");
        Objects.requireNonNull(totalsAfter, "totalsAfter");
        Objects.requireNonNull(hasPermission, "hasPermission");
        Objects.requireNonNull(rollPasses, "rollPasses");
    }
}
