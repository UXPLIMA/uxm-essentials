package com.uxplima.uxmessentials.vote.application.port;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.domain.reward.RewardGrant;

public interface RewardApplier {

    void apply(PlayerRef voter, boolean online, RewardGrant grant);

    default void queueAll(PlayerRef voter, List<RewardGrant> grants, Runnable afterQueued) {
        Objects.requireNonNull(voter, "voter");
        Objects.requireNonNull(grants, "grants");
        Objects.requireNonNull(afterQueued, "afterQueued");
        for (RewardGrant grant : grants) {
            apply(voter, false, grant);
        }
        afterQueued.run();
    }
}
