package com.uxplima.uxmessentials.vanish.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;

public record VanishToggled(PlayerRef player, boolean vanished, VanishLevel level) implements VanishEvent {

    public VanishToggled {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(level, "level");
    }
}
