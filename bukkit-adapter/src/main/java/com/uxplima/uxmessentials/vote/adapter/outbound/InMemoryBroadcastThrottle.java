package com.uxplima.uxmessentials.vote.adapter.outbound;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vote.application.port.BroadcastThrottle;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class InMemoryBroadcastThrottle implements BroadcastThrottle {

    private final ConcurrentHashMap<UUID, Instant> lastBroadcast = new ConcurrentHashMap<>();

    @Override
    public Optional<Instant> lastBroadcastAt(PlayerRef voter) {
        Objects.requireNonNull(voter, "voter");
        return Optional.ofNullable(lastBroadcast.get(voter.uuid()));
    }

    @Override
    public void recordBroadcast(PlayerRef voter, Instant at) {
        Objects.requireNonNull(voter, "voter");
        Objects.requireNonNull(at, "at");
        lastBroadcast.put(voter.uuid(), at);
    }
}
