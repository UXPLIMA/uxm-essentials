package com.uxplima.uxmessentials.security.application.port;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AttemptStore {

    Optional<Instant> lockedUntil(UUID player);

    int addFailure(UUID player);

    void lock(UUID player, Instant until);

    void clearFailures(UUID player);

    void refundFailure(UUID player);

    void clearExpired(UUID player, Instant now);

    boolean clear(UUID player, Instant now);
}
