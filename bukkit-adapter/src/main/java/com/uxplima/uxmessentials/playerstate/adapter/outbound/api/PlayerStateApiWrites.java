package com.uxplima.uxmessentials.playerstate.adapter.outbound.api;

import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.adapter.PlayerStateServices;
import com.uxplima.uxmessentials.playerstate.application.Feed;
import com.uxplima.uxmessentials.playerstate.application.Heal;
import com.uxplima.uxmessentials.playerstate.application.SetGamemode;
import com.uxplima.uxmessentials.playerstate.application.SetSpeed;
import com.uxplima.uxmessentials.playerstate.application.ToggleFly;
import com.uxplima.uxmessentials.playerstate.application.ToggleGod;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record PlayerStateApiWrites(
        ToggleGod god, ToggleFly fly, SetGamemode gameMode, SetSpeed speed, Heal heal, Feed feed) {

    public PlayerStateApiWrites {
        Objects.requireNonNull(god, "god");
        Objects.requireNonNull(fly, "fly");
        Objects.requireNonNull(gameMode, "gameMode");
        Objects.requireNonNull(speed, "speed");
        Objects.requireNonNull(heal, "heal");
        Objects.requireNonNull(feed, "feed");
    }

    public static PlayerStateApiWrites of(PlayerStateServices services) {
        Objects.requireNonNull(services, "services");
        return new PlayerStateApiWrites(
                services.toggleGod(),
                services.toggleFly(),
                services.setGamemode(),
                services.setSpeed(),
                services.heal(),
                services.feed());
    }
}
