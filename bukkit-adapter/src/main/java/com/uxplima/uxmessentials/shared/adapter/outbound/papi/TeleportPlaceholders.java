package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.time.Duration;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface TeleportPlaceholders {

    Optional<Duration> cooldownRemaining(PlayerRef who);

    Optional<Duration> warmupRemaining(PlayerRef who);

    Optional<BackView> backLocation(PlayerRef who);

    int incomingRequests(PlayerRef who);

    boolean hasOutgoingRequest(PlayerRef who);

    boolean acceptingRequests(PlayerRef who);

    record BackView(String world, int blockX, int blockY, int blockZ) {}
}
