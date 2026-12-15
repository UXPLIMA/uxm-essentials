package com.uxplima.uxmessentials.shared.network;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record VotePartyFired(
        String originServer,
        UUID partyId,
        int threshold,
        Reach reach,
        Set<UUID> voters,
        Instant firedAt,
        boolean bothCarriers)
        implements NetworkMessage {

    public static final Instant UNKNOWN_TIME = Instant.EPOCH;

    public static final UUID NO_ID = new UUID(0L, 0L);

    public VotePartyFired(String originServer, UUID partyId, int threshold, Reach reach, Set<UUID> voters) {
        this(originServer, partyId, threshold, reach, voters, UNKNOWN_TIME, false);
    }

    public VotePartyFired {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(firedAt, "firedAt");
        Objects.requireNonNull(partyId, "partyId");
        Objects.requireNonNull(reach, "reach");
        Objects.requireNonNull(voters, "voters");
        if (originServer.isBlank()) {
            throw new IllegalArgumentException("originServer must not be blank");
        }
        if (threshold < 0) {
            throw new IllegalArgumentException("threshold must not be negative: " + threshold);
        }
        if (reach != Reach.VOTERS && !voters.isEmpty()) {
            throw new IllegalArgumentException("voters travel only with reach VOTERS, not " + reach);
        }
        voters = Set.copyOf(voters);
    }

    public boolean firedBefore(Instant listeningSince) {
        Objects.requireNonNull(listeningSince, "listeningSince");
        return bothCarriers && !UNKNOWN_TIME.equals(firedAt) && firedAt.isBefore(listeningSince);
    }

    public boolean identified() {
        return !NO_ID.equals(partyId);
    }

    @Override
    public MessageType type() {
        return MessageType.VOTE_PARTY_FIRED;
    }

    public enum Reach {
        NONE(0),
        EVERYONE(1),
        VOTERS(2);

        private final byte wireTag;

        Reach(int wireTag) {
            this.wireTag = (byte) wireTag;
        }

        public byte wireTag() {
            return wireTag;
        }

        public static Reach fromWireTag(byte wireTag) {
            for (Reach reach : values()) {
                if (reach.wireTag == wireTag) {
                    return reach;
                }
            }
            throw new IllegalArgumentException("unknown vote party reach: " + wireTag);
        }
    }
}
