package com.uxplima.uxmessentials.ranks.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record PlayerPrestiged(PlayerRef who, int level, double rewardMultiplier) implements RankEvent {

    public PlayerPrestiged {
        Objects.requireNonNull(who, "who");
        if (level < 1) {
            throw new IllegalArgumentException("a prestige level of at least one has been reached: " + level);
        }
    }
}
