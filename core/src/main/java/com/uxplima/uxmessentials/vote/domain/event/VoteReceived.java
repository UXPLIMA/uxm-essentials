package com.uxplima.uxmessentials.vote.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record VoteReceived(PlayerRef voter, String service) implements VoteEvent {

    public VoteReceived {
        Objects.requireNonNull(voter, "voter");
        Objects.requireNonNull(service, "service");
    }
}
