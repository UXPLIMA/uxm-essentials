package com.uxplima.uxmessentials.vote.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.VoteRepository;
import com.uxplima.uxmessentials.vote.domain.VoteMessageKey;
import com.uxplima.uxmessentials.vote.domain.VoteTally;

public final class ShowVoteTotals {

    private final VoteRepository repository;
    private final Notifier notifier;

    public ShowVoteTotals(VoteRepository repository, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void show(PlayerRef viewer, PlayerRef target) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");

        VoteTally tally = repository.totalsOf(target);
        notifier.send(
                viewer,
                VoteMessageKey.VOTE_TOTAL,
                Map.of(
                        "player", target.name(),
                        "daily", Long.toString(tally.daily()),
                        "weekly", Long.toString(tally.weekly()),
                        "monthly", Long.toString(tally.monthly()),
                        "alltime", Long.toString(tally.alltime()),
                        "current_streak", Long.toString(tally.currentStreak()),
                        "best_streak", Long.toString(tally.bestStreak())));
    }
}
