package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

import com.uxplima.uxmessentials.messaging.application.port.MuteAnswer;
import com.uxplima.uxmessentials.messaging.application.port.MutePolicy;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.moderation.domain.event.ModerationEvent;
import com.uxplima.uxmessentials.moderation.domain.event.MuteInherited;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerMuted;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerUnmuted;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class OnlineMutes implements MutePolicy {

    static final Duration RETRY_AFTER = Duration.ofSeconds(2);

    static final Duration RETRY_CAP = Duration.ofSeconds(30);

    private final ModerationRepository repository;
    private final Scheduler scheduler;
    private final Clock clock;
    private final ReadFailureLog failures;
    private final AtomicLong changes = new AtomicLong();
    private final ConcurrentHashMap<UUID, Known> known = new ConcurrentHashMap<>();
    private final Set<UUID> reading = ConcurrentHashMap.newKeySet();

    public OnlineMutes(ModerationRepository repository, Scheduler scheduler, Clock clock, Logger log) {
        this(repository, scheduler, clock, log, System::nanoTime);
    }

    OnlineMutes(ModerationRepository repository, Scheduler scheduler, Clock clock, Logger log, LongSupplier nanoTime) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.failures = new ReadFailureLog(Objects.requireNonNull(log, "log"), nanoTime);
    }

    public void joined(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        known.put(player.uuid(), new Known(player, changes.incrementAndGet(), Optional.empty()));
        wantRead(player.uuid());
    }

    public void left(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        known.remove(player.uuid());
    }

    public void onEvent(ModerationEvent event) {
        Objects.requireNonNull(event, "event");
        if (event instanceof PlayerMuted muted) {
            set(muted.target().uuid(), Optional.of(muted.mute()));
        } else if (event instanceof MuteInherited inherited) {
            set(inherited.target().uuid(), Optional.of(inherited.mute()));
        } else if (event instanceof PlayerUnmuted unmuted) {
            set(unmuted.target().uuid(), Optional.of(MuteState.none()));
        }
    }

    public void changedElsewhere(UUID player) {
        Objects.requireNonNull(player, "player");
        if (known.containsKey(player)) {
            set(player, Optional.empty());
            wantRead(player);
        }
    }

    public void refreshAll() {
        List<PlayerRef> players = known.values().stream().map(Known::player).toList();
        if (players.isEmpty()) {
            return;
        }
        long change = changes.incrementAndGet();
        scheduler.async(() -> {
            Map<UUID, MuteState> mutes;
            try {
                mutes = repository.loadMutes(players);
            } catch (RuntimeException failure) {
                failures.failed("online_mute_refresh_failed", "players=" + players.size(), failure);
                return;
            }
            failures.succeeded();
            mutes.forEach((player, mute) -> keep(player, change, mute));
        });
    }

    @Override
    public MuteAnswer check(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Known entry = known.get(who.uuid());
        if (entry == null) {
            return MuteAnswer.UNKNOWN;
        }
        if (entry.mute().isPresent()) {
            return answer(entry.mute().get());
        }
        wantRead(who.uuid());
        return MuteAnswer.UNKNOWN;
    }

    public MutePolicy fresh() {
        return who -> {
            Objects.requireNonNull(who, "who");
            MuteState mute;
            try {
                mute = repository.loadMute(who);
            } catch (RuntimeException failure) {
                failures.failed("mute_check_read_failed", "player=" + who.name(), failure);
                return check(who);
            }
            failures.succeeded();
            return answer(mute);
        };
    }

    private MuteAnswer answer(MuteState mute) {
        return mute.isActiveAt(clock.instant()) ? MuteAnswer.MUTED : MuteAnswer.NOT_MUTED;
    }

    private void set(UUID player, Optional<MuteState> mute) {
        long change = changes.incrementAndGet();
        known.computeIfPresent(player, (uuid, old) -> new Known(old.player(), change, mute));
    }

    private void wantRead(UUID player) {
        if (reading.add(player)) {
            scheduler.async(() -> readUntilKnown(player, 1));
        }
    }

    private void readUntilKnown(UUID player, int firstAttempt) {
        int attempt = firstAttempt;
        while (true) {
            Known entry = known.get(player);
            if (entry == null || entry.mute().isPresent()) {
                reading.remove(player);
                if (!stillUnknown(player) || !reading.add(player)) {
                    return;
                }
                continue;
            }
            long change = changes.get();
            MuteState mute;
            try {
                mute = repository.loadMute(entry.player());
            } catch (RuntimeException failure) {
                failures.failed(
                        "online_mute_read_failed", "player=" + entry.player().name() + " attempt=" + attempt, failure);
                int next = attempt + 1;
                scheduler.asyncAfter(retryAfter(attempt), () -> readUntilKnown(player, next));
                return;
            }
            failures.succeeded();
            attempt = 1;
            keep(player, change, mute);
        }
    }

    private boolean stillUnknown(UUID player) {
        Known entry = known.get(player);
        return entry != null && entry.mute().isEmpty();
    }

    private static Duration retryAfter(int attempt) {
        Duration wait = RETRY_AFTER.multipliedBy(attempt);
        return wait.compareTo(RETRY_CAP) > 0 ? RETRY_CAP : wait;
    }

    private void keep(UUID player, long change, MuteState mute) {
        known.computeIfPresent(
                player,
                (uuid, old) -> old.change() <= change ? new Known(old.player(), change, Optional.of(mute)) : old);
    }

    private record Known(PlayerRef player, long change, Optional<MuteState> mute) {}
}
