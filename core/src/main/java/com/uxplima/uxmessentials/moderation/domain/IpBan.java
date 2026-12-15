package com.uxplima.uxmessentials.moderation.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record IpBan(
        String ip,
        Optional<Instant> until,
        Optional<String> reason,
        Optional<UUID> target,
        Issuer issuer,
        Instant issuedAt,
        Optional<DrawnReason> drawnReason) {

    public IpBan {
        Objects.requireNonNull(ip, "ip");
        Objects.requireNonNull(until, "until");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(issuer, "issuer");
        Objects.requireNonNull(issuedAt, "issuedAt");
        Objects.requireNonNull(drawnReason, "drawnReason");
        if (ip.isBlank()) {
            throw new IllegalArgumentException("banned ip must not be blank");
        }
    }

    public IpBan(
            String ip,
            Optional<Instant> until,
            Optional<String> reason,
            Optional<UUID> target,
            Issuer issuer,
            Instant issuedAt) {
        this(ip, until, reason, target, issuer, issuedAt, Optional.empty());
    }

    public boolean isActiveAt(Instant now) {
        Objects.requireNonNull(now, "now");
        return until.map(now::isBefore).orElse(true);
    }
}
