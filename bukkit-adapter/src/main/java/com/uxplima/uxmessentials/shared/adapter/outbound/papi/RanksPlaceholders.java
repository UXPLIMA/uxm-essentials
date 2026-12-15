package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface RanksPlaceholders {

    Optional<Standing> standing(PlayerRef who);

    record Standing(String rank, Optional<String> next, int prestige, int position, int total, OptionalLong nextCost) {

        public Standing {
            Objects.requireNonNull(rank, "rank");
            Objects.requireNonNull(next, "next");
            Objects.requireNonNull(nextCost, "nextCost");
        }
    }
}
