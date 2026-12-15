package com.uxplima.uxmessentials.ranks.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.ranks.application.port.PlayerRankRepository;
import com.uxplima.uxmessentials.ranks.domain.PlayerRank;
import com.uxplima.uxmessentials.ranks.domain.Prestige;
import com.uxplima.uxmessentials.ranks.domain.Rank;
import com.uxplima.uxmessentials.ranks.domain.RankId;
import com.uxplima.uxmessentials.ranks.domain.RankLadder;
import com.uxplima.uxmessentials.ranks.domain.event.PlayerRankSet;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;

public final class SetRank {

    private final PlayerRankRepository repository;
    private final RankLadder ladder;
    private final DomainEventPublisher events;

    public SetRank(PlayerRankRepository repository, RankLadder ladder, DomainEventPublisher events) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.ladder = Objects.requireNonNull(ladder, "ladder");
        this.events = Objects.requireNonNull(events, "events");
    }

    public Optional<Rank> setRank(UUID playerId, RankId rankId) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(rankId, "rankId");
        Optional<Rank> target = ladder.rank(rankId);
        if (target.isEmpty()) {
            return Optional.empty();
        }
        Optional<PlayerRank> stored = repository.find(playerId);
        Prestige prestige = stored.map(PlayerRank::prestige).orElse(Prestige.INITIAL);
        repository.save(playerId, rankId, prestige);
        events.publish(new PlayerRankSet(playerId, stored.map(PlayerRank::rankId), rankId));
        return target;
    }
}
