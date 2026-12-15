package com.uxplima.uxmessentials.playerwarps.application;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.playerwarps.domain.RentDecision;
import com.uxplima.uxmessentials.playerwarps.domain.RentState;
import com.uxplima.uxmessentials.playerwarps.domain.WarpStatus;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RentPolicy {

    public RentDecision decide(WarpStatus status, RentState rent, Instant now, RentConfig cfg) {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(rent, "rent");
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(cfg, "cfg");
        if (!cfg.enabled()) {
            return RentDecision.NONE;
        }
        return switch (status) {
            case ACTIVE -> lapsed(now, rent.paidUntil()) ? RentDecision.DUE : RentDecision.NONE;
            case SUSPENDED -> archiveDue(now, rent) ? RentDecision.ARCHIVE : RentDecision.RETRY;
            case ARCHIVED -> RentDecision.NONE;
        };
    }

    private static boolean lapsed(Instant now, Instant paidUntil) {
        return !now.isBefore(paidUntil);
    }

    private static boolean archiveDue(Instant now, RentState rent) {
        return rent.archiveAfter().map(after -> !now.isBefore(after)).orElse(false);
    }
}
