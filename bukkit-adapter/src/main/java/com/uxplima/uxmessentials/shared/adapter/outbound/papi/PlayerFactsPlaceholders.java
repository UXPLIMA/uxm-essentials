package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PlayerFactsPlaceholders {

    Optional<Session> session(PlayerRef who);

    Optional<Account> account(PlayerRef who);

    Optional<HeldItem> held(PlayerRef who, Hand hand);

    OptionalInt itemCount(PlayerRef who, String material);

    Optional<Position> position(PlayerRef who);

    Optional<Identity> identity(PlayerRef who);

    default Optional<Locale> language(PlayerRef who) {
        return Optional.empty();
    }

    Optional<Vitals> vitals(PlayerRef who);

    Optional<Where> where(PlayerRef who);

    OptionalLong statistic(PlayerRef who, String statistic, String qualifier);

    record Position(String world, double x, double y, double z) {}

    record Identity(
            String name,
            String displayName,
            String uuid,
            Optional<String> address,
            String locale,
            String gameMode,
            boolean flying,
            boolean allowFlight,
            float flySpeed,
            float walkSpeed,
            Optional<Position> bed,
            Optional<Position> compass) {}

    record Vitals(
            double health,
            double maxHealth,
            int food,
            float saturation,
            int air,
            int maxAir,
            double armor,
            double absorption,
            boolean burning) {}

    record Where(
            String world,
            String environment,
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            String biome,
            String blockBelow,
            int light) {}

    enum Hand {
        MAIN,
        OFF
    }

    record Session(
            int ping,
            boolean sneaking,
            boolean sprinting,
            boolean op,
            String world,
            long worldTime,
            boolean worldStorming,
            boolean worldThundering,
            int level,
            int totalExperience,
            int experienceToNextLevel,
            float experienceProgress) {}

    record Account(Optional<Instant> firstPlayed, Optional<Instant> lastSeen, Duration playtime, boolean banned) {}

    record HeldItem(
            String type,
            String name,
            int amount,
            int damage,
            int maxDurability,
            List<String> enchantments,
            List<String> lore,
            OptionalInt model) {

        public HeldItem {
            enchantments = List.copyOf(enchantments);
            lore = List.copyOf(lore);
        }
    }
}
