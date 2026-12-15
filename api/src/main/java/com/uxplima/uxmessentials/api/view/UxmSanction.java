package com.uxplima.uxmessentials.api.view;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record UxmSanction(
        UxmSanctionKind kind,
        UUID playerId,
        UxmIssuer issuer,
        Optional<String> reason,
        Instant issuedAt,
        Optional<Instant> expiresAt) {

    public UxmSanction {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(issuer, "issuer");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(issuedAt, "issuedAt");
        Objects.requireNonNull(expiresAt, "expiresAt");
    }

    public boolean isPermanent() {
        return expiresAt.isEmpty();
    }
}
