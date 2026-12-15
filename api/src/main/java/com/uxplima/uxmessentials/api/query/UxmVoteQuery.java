package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmVoteParty;
import com.uxplima.uxmessentials.api.view.UxmVotePeriod;
import com.uxplima.uxmessentials.api.view.UxmVoteRank;
import com.uxplima.uxmessentials.api.view.UxmVoteTotals;

public interface UxmVoteQuery {

    CompletableFuture<UxmVoteTotals> totals(UUID playerId);

    CompletableFuture<List<UxmVoteRank>> top(UxmVotePeriod period, int limit);

    CompletableFuture<UxmVoteParty> party();

    CompletableFuture<Integer> queuedRewards(UUID playerId);
}
