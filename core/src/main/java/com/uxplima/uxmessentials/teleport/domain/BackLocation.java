package com.uxplima.uxmessentials.teleport.domain;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public record BackLocation(Position position, BackCause cause, Instant capturedAt) {

    public BackLocation {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(cause, "cause");
        Objects.requireNonNull(capturedAt, "capturedAt");
    }

    public static BackLocation beforeTeleport(Position position, Instant at) {
        return new BackLocation(position, BackCause.TELEPORT, at);
    }

    public static BackLocation atDeath(Position position, Instant at) {
        return new BackLocation(position, BackCause.DEATH, at);
    }

    public boolean requiresDeathBack() {
        return cause == BackCause.DEATH;
    }

    public Result<Position, TeleportError> resolveReturn(boolean deathBackAllowed) {
        if (requiresDeathBack() && !deathBackAllowed) {
            return Result.err(TeleportError.BACK_ON_DEATH_DENIED);
        }
        return Result.ok(position);
    }

    public Result<Unit, TeleportError> assertReturnable(boolean deathBackAllowed) {
        return resolveReturn(deathBackAllowed).map(p -> Unit.INSTANCE);
    }
}
