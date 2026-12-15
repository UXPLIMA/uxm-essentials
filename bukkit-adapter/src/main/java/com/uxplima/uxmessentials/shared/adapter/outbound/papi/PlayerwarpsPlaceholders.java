package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PlayerwarpsPlaceholders {

    int count(PlayerRef who);

    int limit(PlayerRef who);

    List<PlayerWarpView> list(PlayerRef who);

    Optional<PlayerWarpView> find(PlayerRef who, String name);

    record PlayerWarpView(String name, String owner, String world, int blockX, int blockY, int blockZ, long visits) {

        public PlayerWarpView {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(owner, "owner");
            Objects.requireNonNull(world, "world");
        }
    }
}
