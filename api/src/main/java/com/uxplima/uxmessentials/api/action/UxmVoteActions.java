package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface UxmVoteActions {

    CompletableFuture<UxmOutcome> giveVote(UUID playerId);

    CompletableFuture<UxmOutcome> giveVote(UUID playerId, int amount);

    CompletableFuture<UxmOutcome> addPartyProgress(int votes);
}
