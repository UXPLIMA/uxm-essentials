package com.uxplima.uxmessentials.vote.adapter.outbound.api;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.action.UxmOutcome;
import com.uxplima.uxmessentials.api.action.UxmVoteActions;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.ApiActors;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.ApiValues;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.AsyncActions;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.AddPartyCount;
import com.uxplima.uxmessentials.vote.application.GiveVote;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VoteActions implements UxmVoteActions {

    private final GiveVote give;
    private final AddPartyCount party;
    private final PlayerLookup players;
    private final Scheduler scheduler;
    private final String source;

    public VoteActions(VoteApiWrites writes, PlayerLookup players, Scheduler scheduler, String source) {
        Objects.requireNonNull(writes, "writes");
        this.give = writes.give();
        this.party = writes.party();
        this.players = Objects.requireNonNull(players, "players");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.source = Objects.requireNonNull(source, "source");
    }

    @Override
    public CompletableFuture<UxmOutcome> giveVote(UUID playerId) {
        return giveVote(playerId, 1);
    }

    @Override
    public CompletableFuture<UxmOutcome> giveVote(UUID playerId, int amount) {
        Objects.requireNonNull(playerId, "playerId");
        atLeastOne(amount, "amount");
        PlayerRef target = ApiValues.subject(players, playerId);
        PlayerRef actor = ApiActors.of(source);
        return AsyncActions.perform(scheduler, () -> {
            give.give(actor, target, amount);
            return UxmOutcome.ok();
        });
    }

    @Override
    public CompletableFuture<UxmOutcome> addPartyProgress(int votes) {
        atLeastOne(votes, "votes");
        PlayerRef actor = ApiActors.of(source);
        return AsyncActions.perform(scheduler, () -> {
            party.add(actor, votes);
            return UxmOutcome.ok();
        });
    }

    private static void atLeastOne(int amount, String what) {
        if (amount < 1) {
            throw new IllegalArgumentException(what + " must be at least one: " + amount);
        }
    }
}
