package com.uxplima.uxmessentials.shared.adapter.outbound.warmup;

import java.time.Duration;
import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaFamily;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.application.port.Warmups;
import com.uxplima.uxmessentials.shared.application.port.Warmups.CancelCause;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SchedulerWarmups implements Warmups {

    private final Scheduler scheduler;
    private final Permissions permissions;

    public SchedulerWarmups(Scheduler scheduler, Permissions permissions) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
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
        Objects.requireNonNull(onComplete, "onComplete");
        Objects.requireNonNull(onCancel, "onCancel");
        Objects.requireNonNull(onSuperseded, "onSuperseded");
        Duration duration = resolveDuration(who, kind);
        if (duration.isZero() || duration.isNegative()) {
            onComplete.run();
            return new CompletedWarmup(who);
        }
        PendingWarmup handle = new PendingWarmup(who, onComplete, onCancel, onSuperseded);
        scheduler.asyncAfter(duration, () -> fire(who, handle));
        return handle;
    }

    private void fire(PlayerRef who, PendingWarmup handle) {
        if (handle.isCancelled()) {
            return;
        }
        scheduler.onEntity(who, handle::complete, () -> handle.cancel(CancelCause.QUIT));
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
