package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Optional;
import java.util.OptionalInt;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.VoteRanking;
import com.uxplima.uxmessentials.vote.domain.VotePeriod;

public interface VotePlaceholders {

    long countFor(PlayerRef who, VotePeriod period);

    default long currentStreak(PlayerRef who) {
        return 0;
    }

    default long bestStreak(PlayerRef who) {
        return 0;
    }

    int partyCount();

    int partyThreshold();

    default Optional<VoteRanking> topAt(VotePeriod period, int rank) {
        return Optional.empty();
    }

    default OptionalInt positionOf(PlayerRef who, VotePeriod period) {
        return OptionalInt.empty();
    }
}
