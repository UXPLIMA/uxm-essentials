package com.uxplima.uxmessentials.vote.application;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.VoteRanking;
import com.uxplima.uxmessentials.vote.application.port.VoteRepository;
import com.uxplima.uxmessentials.vote.domain.VoteMessageKey;
import com.uxplima.uxmessentials.vote.domain.VotePeriod;

public final class TopVoters {

    private final VoteRepository repository;
    private final Notifier notifier;
    private final int limit;

    public TopVoters(VoteRepository repository, Notifier notifier, int limit) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be at least one: " + limit);
        }
        this.limit = limit;
    }

    public void top(PlayerRef viewer, VotePeriod period, Function<UUID, String> nameResolver) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(nameResolver, "nameResolver");

        List<VoteRanking> rows = repository.topVoters(period, limit);
        if (rows.isEmpty()) {
            notifier.send(viewer, VoteMessageKey.VOTE_TOP_EMPTY);
            return;
        }

        notifier.send(
                viewer,
                VoteMessageKey.VOTE_TOP_HEADER,
                Map.of(
                        "period", period.name().toLowerCase(Locale.ROOT),
                        "count", Integer.toString(rows.size())));

        for (int i = 0; i < rows.size(); i++) {
            VoteRanking row = rows.get(i);
            String displayName = nameResolver.apply(row.player().uuid());
            notifier.send(
                    viewer,
                    VoteMessageKey.VOTE_TOP_ENTRY,
                    Map.of(
                            "rank", Integer.toString(i + 1),
                            "player", displayName,
                            "votes", Long.toString(row.votes())));
        }
    }

    public void top(PlayerRef viewer, VotePeriod period) {
        top(viewer, period, uuid -> uuid.toString());
    }
}
