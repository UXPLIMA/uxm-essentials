package com.uxplima.uxmessentials.security.domain.event;

import java.time.Duration;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record AccountLockedOut(PlayerRef player, Duration lockout, boolean banned) implements SecurityEvent {

    public AccountLockedOut {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(lockout, "lockout");
        if (lockout.isNegative()) {
            throw new IllegalArgumentException("lockout must not be negative: " + lockout);
        }
    }
}
