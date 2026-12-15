package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface HomesPlaceholders {

    int count(PlayerRef who);

    int limit(PlayerRef who);

    List<HomeView> list(PlayerRef who);

    record HomeView(String name, String world, int blockX, int blockY, int blockZ) {

        public HomeView {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(world, "world");
        }
    }
}
