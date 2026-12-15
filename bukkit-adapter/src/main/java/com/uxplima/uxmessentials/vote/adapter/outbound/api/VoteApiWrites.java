package com.uxplima.uxmessentials.vote.adapter.outbound.api;

import java.util.Objects;

import com.uxplima.uxmessentials.vote.adapter.VoteServices;
import com.uxplima.uxmessentials.vote.application.AddPartyCount;
import com.uxplima.uxmessentials.vote.application.GiveVote;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record VoteApiWrites(GiveVote give, AddPartyCount party) {

    public VoteApiWrites {
        Objects.requireNonNull(give, "give");
        Objects.requireNonNull(party, "party");
    }

    public static VoteApiWrites of(VoteServices services) {
        Objects.requireNonNull(services, "services");
        return new VoteApiWrites(services.giveVote(), services.addPartyCount());
    }
}
