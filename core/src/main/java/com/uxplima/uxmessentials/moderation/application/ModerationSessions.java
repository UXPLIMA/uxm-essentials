package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ModerationSessions {

    private final ModerationRepository repository;
    private final JailCountdown countdown;
    private final StorageLane lane;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, Instant> started = new ConcurrentHashMap<>();

    public ModerationSessions(ModerationRepository repository, JailCountdown countdown, StorageLane lane, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.countdown = Objects.requireNonNull(countdown, "countdown");
        this.lane = Objects.requireNonNull(lane, "lane");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void joined(PlayerRef player, Optional<String> address) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(address, "address");
        Instant now = clock.instant();
        started.put(player.uuid(), now);
        lane.background(player, () -> {
            repository.recordSeen(player, address, now);
            countdown.onJoin(player);
        });
    }

    public void respawned(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        lane.background(player, () -> countdown.onJoin(player));
    }

    public void left(PlayerRef player, Optional<String> address) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(address, "address");
        Instant now = clock.instant();
        Instant start = started.remove(player.uuid());
        Optional<Duration> visit = start == null ? Optional.empty() : Optional.of(Duration.between(start, now));
        lane.background(player, () -> {
            visit.ifPresent(online -> countdown.onTick(player, online));
            repository.recordSeen(player, address, now);
        });
    }
}
