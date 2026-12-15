package com.uxplima.uxmessentials.playerwarps.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record BanRecord(
        UUID player, Optional<Instant> until, Optional<String> reason, Optional<UUID> bannedBy, Instant bannedAt) {

    public BanRecord {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(until, "until");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(bannedBy, "bannedBy");
        Objects.requireNonNull(bannedAt, "bannedAt");
    }

    public boolean isActiveAt(Instant now) {
        Objects.requireNonNull(now, "now");
        return until.isEmpty() || now.isBefore(until.get());
    }
}
