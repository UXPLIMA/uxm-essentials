package com.uxplima.uxmessentials.economy.application;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.UUID;

import com.uxplima.uxmessentials.economy.application.port.DailyRewardLedger;

public final class ClaimDailyReward {

    private final DailyRewardLedger ledger;
    private final Clock clock;
    private final Duration window;

    public ClaimDailyReward(DailyRewardLedger ledger, Clock clock, Duration window) {
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.window = Objects.requireNonNull(window, "window");
    }

    public boolean claim(UUID player, OptionalLong localStamp) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(localStamp, "localStamp");
        if (localStamp.isPresent()) {
            ledger.keepLatest(player, localStamp.getAsLong());
        }
        return ledger.claimIfDue(player, clock.millis(), window.toMillis());
    }
}
