package com.uxplima.uxmessentials.shared.network;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record VoteRewardsQueued(
        String originServer, UUID voteId, UUID player, String service, Instant sentAt, boolean bothCarriers)
        implements NetworkMessage {

    public static final Instant UNKNOWN_TIME = Instant.EPOCH;

    public VoteRewardsQueued(String originServer, UUID voteId, UUID player, String service) {
        this(originServer, voteId, player, service, UNKNOWN_TIME, false);
    }

    public VoteRewardsQueued {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(voteId, "voteId");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(service, "service");
        Objects.requireNonNull(sentAt, "sentAt");
    }

    public boolean sentBefore(Instant listeningSince) {
        Objects.requireNonNull(listeningSince, "listeningSince");
        return bothCarriers && !UNKNOWN_TIME.equals(sentAt) && sentAt.isBefore(listeningSince);
    }

    @Override
    public MessageType type() {
        return MessageType.VOTE_REWARDS_QUEUED;
    }
}
