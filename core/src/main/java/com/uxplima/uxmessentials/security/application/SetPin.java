package com.uxplima.uxmessentials.security.application;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.security.application.port.TwoFactorRegistration;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRepository;
import com.uxplima.uxmessentials.security.domain.PinPolicy;

public final class SetPin {

    private final TwoFactorRepository repository;
    private final PinPolicy pinPolicy;

    public SetPin(TwoFactorRepository repository, PinPolicy pinPolicy) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.pinPolicy = Objects.requireNonNull(pinPolicy, "pinPolicy");
    }

    public PinSetResult validate(String rawPin) {
        Objects.requireNonNull(rawPin, "rawPin");
        return switch (pinPolicy.validate(rawPin)) {
            case OK -> PinSetResult.SET;
            case TOO_SHORT -> PinSetResult.TOO_SHORT;
            case TOO_LONG -> PinSetResult.TOO_LONG;
            case NOT_NUMERIC -> PinSetResult.NOT_NUMERIC;
            case BLOCKED -> PinSetResult.BLOCKED;
        };
    }

    public PinSetResult set(UUID playerId, String rawPin) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(rawPin, "rawPin");
        if (repository.find(playerId).map(TwoFactorRegistration::pinSet).orElse(false)) {
            return PinSetResult.ALREADY_SET;
        }
        return switch (pinPolicy.validate(rawPin)) {
            case OK -> {
                repository.setPin(playerId, rawPin);
                yield PinSetResult.SET;
            }
            case TOO_SHORT -> PinSetResult.TOO_SHORT;
            case TOO_LONG -> PinSetResult.TOO_LONG;
            case NOT_NUMERIC -> PinSetResult.NOT_NUMERIC;
            case BLOCKED -> PinSetResult.BLOCKED;
        };
    }
}
