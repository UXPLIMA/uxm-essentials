package com.uxplima.uxmessentials.security.application;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.security.application.port.TwoFactorRegistration;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRepository;
import com.uxplima.uxmessentials.security.domain.PinPolicy;

public final class ChangePin {

    private final TwoFactorRepository repository;
    private final AttemptLimiter limiter;
    private final PinPolicy pinPolicy;

    public ChangePin(TwoFactorRepository repository, AttemptLimiter limiter, PinPolicy pinPolicy) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.limiter = Objects.requireNonNull(limiter, "limiter");
        this.pinPolicy = Objects.requireNonNull(pinPolicy, "pinPolicy");
    }

    public PinChangeResult change(UUID playerId, String oldPin, String newPin, Instant now) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(oldPin, "oldPin");
        Objects.requireNonNull(newPin, "newPin");
        Objects.requireNonNull(now, "now");
        TwoFactorRegistration registration = repository.find(playerId).orElse(null);
        if (registration == null || !registration.pinSet()) {
            return limiter.isLockedOut(playerId, now) ? PinChangeResult.LOCKED_OUT : PinChangeResult.NOT_SET;
        }
        AttemptLimiter.Checked checked = limiter.check(playerId, now, () -> {
            TwoFactorRepository.PinCheck stored = repository.pinCheck(playerId);
            return () -> stored.matches(oldPin);
        });
        switch (checked.verdict()) {
            case PASSED -> {}
            case WRONG -> {
                return PinChangeResult.INVALID_PIN;
            }
            case LOCKED_NOW, ALREADY_LOCKED -> {
                return PinChangeResult.LOCKED_OUT;
            }
            case BUSY -> {
                return PinChangeResult.BUSY;
            }
        }
        return switch (pinPolicy.validate(newPin)) {
            case OK -> {
                repository.setPin(playerId, newPin);
                yield PinChangeResult.CHANGED;
            }
            case TOO_SHORT -> PinChangeResult.TOO_SHORT;
            case TOO_LONG -> PinChangeResult.TOO_LONG;
            case NOT_NUMERIC -> PinChangeResult.NOT_NUMERIC;
            case BLOCKED -> PinChangeResult.BLOCKED;
        };
    }
}
