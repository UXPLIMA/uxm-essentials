package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface WarpsPlaceholders {

    int count(PlayerRef who);

    List<String> accessibleNames(PlayerRef who);

    Optional<WarpView> find(PlayerRef who, String name);

    record WarpView(String world, int blockX, int blockY, int blockZ, long visits, String owner, BigDecimal cost) {

        public WarpView {
            Objects.requireNonNull(world, "world");
            Objects.requireNonNull(owner, "owner");
            Objects.requireNonNull(cost, "cost");
        }
    }
}
