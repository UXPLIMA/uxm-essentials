package com.uxplima.uxmessentials.security.application;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.security.application.port.TwoFactorRegistration;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRepository;

public final class RemovePin {

    private final TwoFactorRepository repository;
    private final AttemptLimiter limiter;

    public RemovePin(TwoFactorRepository repository, AttemptLimiter limiter) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.limiter = Objects.requireNonNull(limiter, "limiter");
    }

    public PinRemoveResult remove(UUID playerId, String pin, Instant now) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(pin, "pin");
        Objects.requireNonNull(now, "now");
        TwoFactorRegistration registration = repository.find(playerId).orElse(null);
        if (registration == null || !registration.pinSet()) {
            return limiter.isLockedOut(playerId, now) ? PinRemoveResult.LOCKED_OUT : PinRemoveResult.NOT_SET;
        }
        AttemptLimiter.Checked checked = limiter.check(playerId, now, () -> {
            TwoFactorRepository.PinCheck stored = repository.pinCheck(playerId);
            return () -> stored.matches(pin);
        });
        switch (checked.verdict()) {
            case PASSED -> {}
            case WRONG -> {
                return PinRemoveResult.INVALID_PIN;
            }
            case LOCKED_NOW, ALREADY_LOCKED -> {
                return PinRemoveResult.LOCKED_OUT;
            }
            case BUSY -> {
                return PinRemoveResult.BUSY;
            }
        }
        repository.clearPin(playerId);
        return PinRemoveResult.REMOVED;
    }
}
