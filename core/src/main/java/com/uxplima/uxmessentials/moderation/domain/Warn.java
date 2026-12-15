package com.uxplima.uxmessentials.moderation.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record Warn(Issuer issuer, Optional<String> reason, Instant issuedAt, Optional<Instant> expiresAt) {

    public Warn {
        Objects.requireNonNull(issuer, "issuer");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(issuedAt, "issuedAt");
        Objects.requireNonNull(expiresAt, "expiresAt");
    }

    public static Warn standing(Issuer issuer, Optional<String> reason, Instant issuedAt) {
        return new Warn(issuer, reason, issuedAt, Optional.empty());
    }

    public static Warn timed(Issuer issuer, Optional<String> reason, Instant issuedAt, Instant expiresAt) {
        Objects.requireNonNull(expiresAt, "expiresAt");
        return new Warn(issuer, reason, issuedAt, Optional.of(expiresAt));
    }

    public static Warn of(Issuer issuer, @org.jspecify.annotations.Nullable String reason, Instant issuedAt) {
        return standing(issuer, Optional.ofNullable(reason).filter(r -> !r.isBlank()), issuedAt);
    }

    public boolean isExpiredAt(Instant now) {
        Objects.requireNonNull(now, "now");
        return expiresAt.map(now::isAfter).orElse(false);
    }
}
