package com.uxplima.uxmessentials.customcommands.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.customcommands.adapter.inbound.listener.CommandWarmupTracker;
import com.uxplima.uxmessentials.shared.application.port.PlayerLocator;
import com.uxplima.uxmessentials.shared.application.port.Warmups;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TrackingCommandWarmups implements Warmups {

    private final Warmups delegate;
    private final CommandWarmupTracker tracker;
    private final PlayerLocator locator;

    public TrackingCommandWarmups(Warmups delegate, CommandWarmupTracker tracker, PlayerLocator locator) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.tracker = Objects.requireNonNull(tracker, "tracker");
        this.locator = Objects.requireNonNull(locator, "locator");
    }

    @Override
    public WarmupHandle begin(PlayerRef who, WarmupKind kind, Runnable onComplete, Runnable onCancel) {
        return begin(who, kind, onComplete, onCancel, onCancel);
    }

    @Override
    public WarmupHandle begin(
            PlayerRef who, WarmupKind kind, Runnable onComplete, Runnable onCancel, Runnable onSuperseded) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(onComplete, "onComplete");
        Objects.requireNonNull(onCancel, "onCancel");
        Objects.requireNonNull(onSuperseded, "onSuperseded");
        Optional<Position> origin = locator.locate(who);
        tracker.supersede(who.uuid());
        AtomicReference<WarmupHandle> started = new AtomicReference<>();
        WarmupHandle handle = delegate.begin(
                who,
                kind,
                forgetting(who, started, onComplete),
                forgetting(who, started, onCancel),
                forgetting(who, started, onSuperseded));
        started.set(handle);
        origin.ifPresent(at -> tracker.arm(who, at, handle));
        return handle;
    }

    private Runnable forgetting(PlayerRef who, AtomicReference<WarmupHandle> started, Runnable then) {
        return () -> {
            WarmupHandle self = started.get();
            if (self != null) {
                tracker.forget(who.uuid(), self);
            }
            then.run();
        };
    }
}
