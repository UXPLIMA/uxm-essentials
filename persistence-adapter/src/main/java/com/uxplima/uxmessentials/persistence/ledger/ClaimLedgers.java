package com.uxplima.uxmessentials.persistence.ledger;

import java.time.Clock;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.application.port.DailyRewardLedger;
import com.uxplima.uxmessentials.kits.application.port.PendingKitResets;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.application.port.PlayerClaimLedger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ClaimLedgers {

    private ClaimLedgers() {}

    public static PlayerClaimLedger claims(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqPlayerClaimLedger(persistence.dsl());
    }

    public static PendingKitResets kitResets(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqPendingKitResets(persistence.dsl(), Clock.systemUTC());
    }

    public static DailyRewardLedger dailyRewards(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqDailyRewardLedger(persistence.dsl());
    }
}
