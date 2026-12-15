package com.uxplima.uxmessentials.security.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.security.domain.TwoFactorSecret;

public interface TwoFactorRepository {

    Optional<TwoFactorRegistration> find(UUID playerId);

    void enableTotp(UUID playerId, TwoFactorSecret secret);

    void setPin(UUID playerId, String plaintextPin);

    PinCheck pinCheck(UUID playerId);

    default boolean verifyPin(UUID playerId, String candidate) {
        return pinCheck(playerId).matches(candidate);
    }

    @FunctionalInterface
    interface PinCheck {

        PinCheck NONE = candidate -> false;

        boolean matches(String candidate);
    }

    void clearTotp(UUID playerId);

    void clearPin(UUID playerId);

    void recordTotpStep(UUID playerId, long step);

    void delete(UUID playerId);
}
