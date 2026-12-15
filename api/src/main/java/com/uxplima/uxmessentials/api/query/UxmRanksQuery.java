package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmRank;
import com.uxplima.uxmessentials.api.view.UxmRankStanding;

public interface UxmRanksQuery {

    List<UxmRank> ladder();

    CompletableFuture<Optional<UxmRankStanding>> standingOf(UUID playerId);

    CompletableFuture<Boolean> canRankUp(UUID playerId);
}
