package com.uxplima.uxmessentials.vote.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface VoteContext {

    String worldOf(PlayerRef voter);

    boolean hasPermission(PlayerRef voter, String node);

    boolean roll(int chancePercent);

    boolean isOnline(PlayerRef voter);

    default boolean isOnlineElsewhere(PlayerRef voter) {
        return false;
    }
}
