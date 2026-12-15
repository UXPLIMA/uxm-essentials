package com.uxplima.uxmessentials.playerwarps.application.port;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;

public record RentArchiveCursor(Instant archiveAfter, PlayerWarpId id) {

    public RentArchiveCursor {
        Objects.requireNonNull(archiveAfter, "archiveAfter");
        Objects.requireNonNull(id, "id");
    }
}
