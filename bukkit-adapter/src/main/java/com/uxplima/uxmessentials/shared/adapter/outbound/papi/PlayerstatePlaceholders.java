package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.time.Duration;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PlayerstatePlaceholders {

    Optional<Snapshot> snapshot(PlayerRef who);

    record Snapshot(
            String gamemode,
            boolean flightAllowed,
            boolean flying,
            boolean god,
            float walkSpeed,
            float flySpeed,
            double health,
            double maxHealth,
            int food,
            int level,
            float experienceProgress,
            String world,
            int blockX,
            int blockY,
            int blockZ,
            String biome,
            Duration playtime) {

        public Snapshot {
            java.util.Objects.requireNonNull(gamemode, "gamemode");
            java.util.Objects.requireNonNull(world, "world");
            java.util.Objects.requireNonNull(biome, "biome");
            java.util.Objects.requireNonNull(playtime, "playtime");
        }
    }
}
