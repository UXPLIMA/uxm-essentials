package com.uxplima.uxmessentials.security.application.port;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.security.domain.TwoFactorSecret;
import org.jspecify.annotations.Nullable;

public record TwoFactorRegistration(
        UUID playerId, @Nullable TwoFactorSecret secret, boolean pinSet, Instant enrolledAt, long lastTotpStep) {

    public TwoFactorRegistration {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(enrolledAt, "enrolledAt");
    }

    public Optional<TwoFactorSecret> totpSecret() {
        return Optional.ofNullable(secret);
    }

    public boolean totpEnabled() {
        return secret != null;
    }

    public boolean hasAnyFactor() {
        return secret != null || pinSet;
    }
}
