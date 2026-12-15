package com.uxplima.uxmessentials.security.application;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.security.application.port.TrustStore;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRegistration;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRepository;
import com.uxplima.uxmessentials.security.application.port.VerifiedSessions;

public final class ResetFactors {

    private final TwoFactorRepository repository;
    private final TrustStore trustStore;
    private final VerifiedSessions sessions;

    public ResetFactors(TwoFactorRepository repository, TrustStore trustStore, VerifiedSessions sessions) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.trustStore = Objects.requireNonNull(trustStore, "trustStore");
        this.sessions = Objects.requireNonNull(sessions, "sessions");
    }

    public ResetResult reset(UUID playerId, FactorScope scope) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(scope, "scope");
        TwoFactorRegistration registration = repository.find(playerId).orElse(null);
        if (registration == null || !holdsSomethingIn(registration, scope)) {
            return ResetResult.NOTHING_TO_RESET;
        }
        switch (scope) {
            case TOTP -> repository.clearTotp(playerId);
            case PIN -> repository.clearPin(playerId);
            case ALL -> repository.delete(playerId);
        }
        sessions.revoke(playerId);
        if (repository.find(playerId).map(TwoFactorRegistration::hasAnyFactor).orElse(false)) {
            return ResetResult.RESET;
        }
        trustStore.revoke(playerId);
        return ResetResult.RESET;
    }

    private static boolean holdsSomethingIn(TwoFactorRegistration registration, FactorScope scope) {
        return switch (scope) {
            case TOTP -> registration.totpEnabled();
            case PIN -> registration.pinSet();
            case ALL -> registration.hasAnyFactor();
        };
    }

    public enum ResetResult {
        RESET,
        NOTHING_TO_RESET
    }
}
