package com.uxplima.uxmessentials.ranks.adapter.outbound.api;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.ranks.application.Prestige;
import com.uxplima.uxmessentials.ranks.application.Rankup;
import com.uxplima.uxmessentials.ranks.application.SetRank;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record RanksApiWrites(Rankup rankup, SetRank setRank, Optional<Prestige> prestige) {

    public RanksApiWrites {
        Objects.requireNonNull(rankup, "rankup");
        Objects.requireNonNull(setRank, "setRank");
        Objects.requireNonNull(prestige, "prestige");
    }
}
