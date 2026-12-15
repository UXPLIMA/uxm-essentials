package com.uxplima.uxmessentials.playerwarps.application.port;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record RentReminderCandidate(
        PlayerWarpId id, PlayerRef owner, PlayerWarpName warp, Instant paidUntil, int remindedStage) {

    public RentReminderCandidate {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(warp, "warp");
        Objects.requireNonNull(paidUntil, "paidUntil");
        if (remindedStage < 0) {
            throw new IllegalArgumentException("reminded stage must not be negative: " + remindedStage);
        }
    }
}
