package com.uxplima.uxmessentials.teleport.application;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.teleport.application.port.BackLocationStore;
import com.uxplima.uxmessentials.teleport.domain.BackLocation;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.TeleportError;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;
import com.uxplima.uxmessentials.teleport.domain.event.BackLocationCaptured;

public final class CaptureBack {

    private final BackLocationStore store;
    private final TeleportEngine engine;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final Clock clock;

    public CaptureBack(
            BackLocationStore store,
            TeleportEngine engine,
            Notifier notifier,
            DomainEventPublisher events,
            Clock clock) {
        this.store = Objects.requireNonNull(store, "store");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void captureBeforeTeleport(PlayerRef who, Position from) {
        capture(who, BackLocation.beforeTeleport(from, clock.instant()));
    }

    public void captureOnDeath(PlayerRef who, Position deathPoint) {
        capture(who, BackLocation.atDeath(deathPoint, clock.instant()));
    }

    public Result<Unit, TeleportError> back(PlayerRef who, boolean deathBackAllowed, long deathDelaySeconds) {
        Objects.requireNonNull(who, "who");
        Optional<BackLocation> current = store.current(who);
        if (current.isEmpty()) {
            notifier.send(who, TeleportMessageKey.BACK_NONE);
            return Result.err(TeleportError.NO_BACK_LOCATION);
        }
        BackLocation location = current.get();
        Result<Position, TeleportError> target = location.resolveReturn(deathBackAllowed);
        if (target.isErr()) {
            notifier.send(who, TeleportMessageKey.BACK_DEATH_DENIED);
            return Result.err(target.errorOrThrow());
        }
        Optional<Long> wait = deathDelayRemaining(location, deathDelaySeconds);
        if (wait.isPresent()) {
            notifier.send(who, TeleportMessageKey.BACK_DEATH_DELAY, Map.of("seconds", Long.toString(wait.get())));
            return Result.err(TeleportError.BACK_ON_DEATH_DELAY);
        }
        return returnTo(who, target.orElseThrow());
    }

    public Result<Unit, TeleportError> backToDeath(PlayerRef who, boolean deathBackAllowed, long deathDelaySeconds) {
        Objects.requireNonNull(who, "who");
        Optional<BackLocation> current = store.current(who);
        if (current.isEmpty() || !current.get().requiresDeathBack()) {
            notifier.send(who, TeleportMessageKey.DEATHBACK_NONE);
            return Result.err(TeleportError.NO_BACK_LOCATION);
        }
        BackLocation location = current.get();
        Result<Position, TeleportError> target = location.resolveReturn(deathBackAllowed);
        if (target.isErr()) {
            notifier.send(who, TeleportMessageKey.BACK_DEATH_DENIED);
            return Result.err(target.errorOrThrow());
        }
        Optional<Long> wait = deathDelayRemaining(location, deathDelaySeconds);
        if (wait.isPresent()) {
            notifier.send(who, TeleportMessageKey.BACK_DEATH_DELAY, Map.of("seconds", Long.toString(wait.get())));
            return Result.err(TeleportError.BACK_ON_DEATH_DELAY);
        }
        return returnTo(who, target.orElseThrow());
    }

    private Result<Unit, TeleportError> returnTo(PlayerRef who, Position target) {
        return engine.launch(who, Destination.at(target), TeleportKind.BACK, ended -> {
            if (ended.landed()) {
                notifier.send(who, TeleportMessageKey.BACK_RETURNED);
            }
        });
    }

    private Optional<Long> deathDelayRemaining(BackLocation location, long deathDelaySeconds) {
        if (deathDelaySeconds <= 0 || !location.requiresDeathBack()) {
            return Optional.empty();
        }
        long elapsed = Duration.between(location.capturedAt(), clock.instant()).toSeconds();
        long remaining = deathDelaySeconds - elapsed;
        return remaining > 0 ? Optional.of(remaining) : Optional.empty();
    }

    private void capture(PlayerRef who, BackLocation location) {
        Objects.requireNonNull(who, "who");
        store.capture(who, location);
        events.publish(new BackLocationCaptured(who, location.position(), location.cause()));
    }
}
