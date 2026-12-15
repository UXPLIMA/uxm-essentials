package com.uxplima.uxmessentials.teleport.adapter.outbound;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaFamily;
import com.uxplima.uxmessentials.shared.application.port.PlayerLocator;
import com.uxplima.uxmessentials.shared.application.port.Warmups;
import com.uxplima.uxmessentials.shared.application.port.Warmups.CancelCause;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.teleport.adapter.inbound.listener.WarmupTracker;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.PendingTeleport;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;
import com.uxplima.uxmessentials.teleport.domain.WarmupCancelToggles;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TrackingWarmups implements Warmups {

    private final Warmups delegate;
    private final WarmupTracker tracker;
    private final Supplier<WarmupCancelToggles> toggles;
    private final Permissions permissions;
    private final Clock clock;
    private final Notifier notifier;
    private final PlayerLocator locator;
    private final Logger log;

    public TrackingWarmups(
            Warmups delegate,
            WarmupTracker tracker,
            Supplier<WarmupCancelToggles> toggles,
            Permissions permissions,
            Clock clock,
            Notifier notifier,
            PlayerLocator locator,
            Logger log) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.tracker = Objects.requireNonNull(tracker, "tracker");
        this.toggles = Objects.requireNonNull(toggles, "toggles");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.locator = Objects.requireNonNull(locator, "locator");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public WarmupHandle begin(PlayerRef who, WarmupKind kind, Runnable onComplete, Runnable onCancel) {
        return begin(who, kind, onComplete, onCancel, onCancel);
    }

    @Override
    public WarmupHandle begin(
            PlayerRef who, WarmupKind kind, Runnable onComplete, Runnable onCancel, Runnable onSuperseded) {
        Objects.requireNonNull(onCancel, "onCancel");
        return begin(who, kind, onComplete, (CancelCause cause) -> onCancel.run(), onSuperseded);
    }

    @Override
    public WarmupHandle begin(
            PlayerRef who,
            WarmupKind kind,
            Runnable onComplete,
            Consumer<CancelCause> onCancel,
            Runnable onSuperseded) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kind, "kind");
        Object ticket = tracker.beginning(who.uuid());
        WarmupHandle handle;
        try {
            handle = beginArmed(who, ticket, kind, onComplete, onCancel, onSuperseded);
        } catch (RuntimeException failure) {
            var ignored = tracker.stillHere(who.uuid(), ticket);
            throw failure;
        }
        if (!tracker.stillHere(who.uuid(), ticket)) {
            tracker.forget(who.uuid(), handle);
            handle.cancel(CancelCause.QUIT);
        }
        return handle;
    }

    private WarmupHandle beginArmed(
            PlayerRef who,
            Object ticket,
            WarmupKind kind,
            Runnable onComplete,
            Consumer<CancelCause> onCancel,
            Runnable onSuperseded) {
        Optional<Position> origin = locator.locate(who);
        tracker.supersede(who.uuid(), ticket);
        AtomicReference<WarmupHandle> started = new AtomicReference<>();
        WarmupHandle handle = delegate.begin(who, kind, wrapComplete(who, started, onComplete), onCancel, onSuperseded);
        started.set(handle);
        if (origin.isEmpty()) {
            handle.cancel(CancelCause.QUIT);
            return handle;
        }
        arm(who, ticket, kind, origin.get(), handle);
        return handle;
    }

    private Runnable wrapComplete(PlayerRef who, AtomicReference<WarmupHandle> started, Runnable onComplete) {
        return () -> {
            WarmupHandle self = started.get();
            if (self != null) {
                tracker.forget(who.uuid(), self);
            }
            onComplete.run();
        };
    }

    private void arm(PlayerRef who, Object ticket, WarmupKind kind, Position origin, WarmupHandle handle) {
        if (handle.isComplete()) {
            return;
        }
        PendingTeleport warmup =
                PendingTeleport.arm(who, TeleportKind.ADMIN, origin, Destination.at(origin), toggles.get());
        Duration waiting = resolveDuration(who, kind);
        if (!tracker.arm(who, ticket, warmup, handle, clock.instant().plus(waiting))) {
            return;
        }
        try {
            notifier.send(
                    who, TeleportMessageKey.WARMUP_STARTED, Map.of("seconds", Long.toString(waiting.toSeconds())));
        } catch (RuntimeException noticeFailure) {
            log.warn("warmup notice for {} could not be sent: {}", who.name(), noticeFailure.toString());
        }
    }

    private Duration resolveDuration(PlayerRef who, WarmupKind kind) {
        if (permissions.has(who, kind.bypassNode())) {
            return Duration.ZERO;
        }
        QuotaFamily family = QuotaFamily.threshold(kind.warmupNode());
        long seconds = permissions
                .resolveQuota(who, family, null, kind.defaultSeconds())
                .orElse(kind.defaultSeconds());
        return Duration.ofSeconds(Math.max(0L, seconds));
    }
}
