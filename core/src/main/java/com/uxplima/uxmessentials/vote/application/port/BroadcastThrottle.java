package com.uxplima.uxmessentials.vote.application.port;

import java.time.Instant;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface BroadcastThrottle {

    Optional<Instant> lastBroadcastAt(PlayerRef voter);

    void recordBroadcast(PlayerRef voter, Instant at);
}
