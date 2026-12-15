package com.uxplima.uxmessentials.vote.application;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.RewardDispatcher;
import com.uxplima.uxmessentials.vote.application.port.VoteRepository;
import com.uxplima.uxmessentials.vote.domain.QueuedReward;

public final class ApplyQueuedRewards {

    private final VoteRepository repository;
    private final RewardDispatcher dispatcher;

    public ApplyQueuedRewards(VoteRepository repository, RewardDispatcher dispatcher) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher");
    }

    public int applyFor(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        if (!repository.hasPending(player)) {
            return 0;
        }
        List<QueuedReward> pending = repository.drainFor(player);
        int total = 0;
        for (QueuedReward reward : pending) {
            dispatcher.dispatch(reward.commands(), player.name());
            total += reward.commands().size();
        }
        return total;
    }
}
