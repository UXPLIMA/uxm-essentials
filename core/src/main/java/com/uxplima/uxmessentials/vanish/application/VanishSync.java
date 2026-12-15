package com.uxplima.uxmessentials.vanish.application;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;

public record VanishSync(UUID player, String playerName, boolean vanished, VanishLevel level) {

    public VanishSync {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(playerName, "playerName");
        Objects.requireNonNull(level, "level");
    }

    public static VanishSync vanished(PlayerRef who, VanishLevel level) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(level, "level");
        return new VanishSync(who.uuid(), who.name(), true, level);
    }

    public static VanishSync revealed(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return new VanishSync(who.uuid(), who.name(), false, VanishLevel.DEFAULT);
    }
}
