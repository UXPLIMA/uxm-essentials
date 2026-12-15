package com.uxplima.uxmessentials.security.adapter.outbound.api;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.action.UxmFailure;
import com.uxplima.uxmessentials.api.action.UxmOutcome;
import com.uxplima.uxmessentials.api.action.UxmSecurityActions;
import com.uxplima.uxmessentials.security.application.AttemptLimiter;
import com.uxplima.uxmessentials.security.application.ForceReverification;
import com.uxplima.uxmessentials.shared.adapter.outbound.api.AsyncActions;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SecurityActions implements UxmSecurityActions {

    private final ForceReverification force;
    private final AttemptLimiter limiter;
    private final Scheduler scheduler;

    public SecurityActions(ForceReverification force, AttemptLimiter limiter, Scheduler scheduler) {
        this.force = Objects.requireNonNull(force, "force");
        this.limiter = Objects.requireNonNull(limiter, "limiter");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public CompletableFuture<UxmOutcome> forceVerification(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return AsyncActions.perform(
                scheduler,
                () -> force.force(playerId) == ForceReverification.ForceResult.FORCED
                        ? UxmOutcome.ok()
                        : UxmOutcome.failed(UxmFailure.NOT_FOUND, "that account holds no second factor to force"));
    }

    @Override
    public CompletableFuture<UxmOutcome> clearLockout(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return AsyncActions.perform(
                scheduler,
                () -> limiter.clearLockout(playerId, java.time.Instant.now())
                        ? UxmOutcome.ok()
                        : UxmOutcome.failed(UxmFailure.ALREADY_IN_STATE, "that account is not locked out"));
    }
}
