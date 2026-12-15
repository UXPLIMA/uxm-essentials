package com.uxplima.uxmessentials.ranks.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.ranks.domain.RankId;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record PlayerRankedUp(PlayerRef who, RankId from, RankId to) implements RankEvent {

    public PlayerRankedUp {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
    }
}
