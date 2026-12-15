package com.uxplima.uxmessentials.ranks.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.ranks.domain.PlayerRank;
import com.uxplima.uxmessentials.ranks.domain.Prestige;
import com.uxplima.uxmessentials.ranks.domain.Rank;
import com.uxplima.uxmessentials.ranks.domain.RankLadder;
import com.uxplima.uxmessentials.ranks.domain.RankStanding;

public final class CurrentRank {

    private final CachedPlayerRankRepository pointers;
    private final RankLadder ladder;

    public CurrentRank(CachedPlayerRankRepository pointers, RankLadder ladder) {
        this.pointers = Objects.requireNonNull(pointers, "pointers");
        this.ladder = Objects.requireNonNull(ladder, "ladder");
    }

    public Optional<RankStanding> of(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return pointers.cached(playerId).flatMap(this::resolve);
    }

    public Optional<RankStanding> load(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return resolve(pointers.find(playerId));
    }

    private Optional<RankStanding> resolve(Optional<PlayerRank> stored) {
        if (stored.isEmpty()) {
            return ladder.first().map(rank -> new RankStanding(rank, Prestige.INITIAL));
        }
        PlayerRank pointer = stored.get();
        Optional<Rank> onLadder = ladder.rank(pointer.rankId());
        if (onLadder.isPresent()) {
            return Optional.of(new RankStanding(onLadder.get(), pointer.prestige()));
        }
        return ladder.first().map(rank -> new RankStanding(rank, pointer.prestige()));
    }
}
