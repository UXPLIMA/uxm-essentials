package com.uxplima.uxmessentials.ranks.application.port;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.ranks.domain.PlayerRank;
import com.uxplima.uxmessentials.ranks.domain.Prestige;
import com.uxplima.uxmessentials.ranks.domain.RankId;

public interface PlayerRankRepository {

    Optional<PlayerRank> find(UUID playerId);

    void save(UUID playerId, RankId rankId, Prestige prestige);

    Map<UUID, Integer> prestiged();
}
