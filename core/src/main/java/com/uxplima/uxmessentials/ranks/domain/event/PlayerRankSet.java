package com.uxplima.uxmessentials.ranks.domain.event;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.ranks.domain.RankId;

public record PlayerRankSet(UUID playerId, Optional<RankId> previous, RankId rank) implements RankEvent {

    public PlayerRankSet {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(previous, "previous");
        Objects.requireNonNull(rank, "rank");
    }
}
