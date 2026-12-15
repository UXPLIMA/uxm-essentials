package com.uxplima.uxmessentials.economy.application.port;

import java.util.UUID;

public interface DailyRewardLedger {

    boolean claimIfDue(UUID player, long now, long windowMillis);

    void keepLatest(UUID player, long claimedAt);
}
