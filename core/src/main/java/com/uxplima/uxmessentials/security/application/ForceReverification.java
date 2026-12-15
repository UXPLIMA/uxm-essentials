package com.uxplima.uxmessentials.security.application;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.security.application.port.TrustStore;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRegistration;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRepository;
import com.uxplima.uxmessentials.security.application.port.VerifiedSessions;

public final class ForceReverification {

    private final TwoFactorRepository repository;
    private final TrustStore trustStore;
    private final VerifiedSessions sessions;

    public ForceReverification(TwoFactorRepository repository, TrustStore trustStore, VerifiedSessions sessions) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.trustStore = Objects.requireNonNull(trustStore, "trustStore");
        this.sessions = Objects.requireNonNull(sessions, "sessions");
    }

    public ForceResult force(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        TwoFactorRegistration registration = repository.find(playerId).orElse(null);
        if (registration == null || !registration.hasAnyFactor()) {
            return ForceResult.NOT_ENROLLED;
        }
        trustStore.revoke(playerId);
        sessions.revoke(playerId);
        return ForceResult.FORCED;
    }

    public enum ForceResult {
        FORCED,
        NOT_ENROLLED
    }
}
