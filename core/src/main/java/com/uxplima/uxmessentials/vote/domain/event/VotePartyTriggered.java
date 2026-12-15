package com.uxplima.uxmessentials.vote.domain.event;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record VotePartyTriggered(int threshold, boolean onlyVoters, Set<UUID> absentVoters) implements VoteEvent {

    public VotePartyTriggered {
        Objects.requireNonNull(absentVoters, "absentVoters");
        if (threshold < 1) {
            throw new IllegalArgumentException("threshold must be at least one: " + threshold);
        }
        if (!onlyVoters && !absentVoters.isEmpty()) {
            throw new IllegalArgumentException("absent voters are listed only for a voters-only party");
        }
        absentVoters = Set.copyOf(absentVoters);
    }
}
