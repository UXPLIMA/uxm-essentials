package com.uxplima.uxmessentials.playerwarps.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record WarpMember(UUID player, WarpRole role, Instant addedAt) {

    public WarpMember {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(addedAt, "addedAt");
    }
}
