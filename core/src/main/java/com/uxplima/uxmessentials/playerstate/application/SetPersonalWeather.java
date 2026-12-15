package com.uxplima.uxmessentials.playerstate.application;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.port.PlayerEffects;
import com.uxplima.uxmessentials.playerstate.domain.PersonalWeather;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class SetPersonalWeather {

    private final PlayerEffects effects;
    private final Notifier notifier;

    public SetPersonalWeather(PlayerEffects effects, Notifier notifier) {
        this.effects = Objects.requireNonNull(effects, "effects");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void apply(PlayerRef who, PersonalWeather weather) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(weather, "weather");
        effects.applyWeather(who, weather);
        if (weather == PersonalWeather.RESET) {
            notifier.send(who, PlayerstateMessageKey.PWEATHER_RESET);
            return;
        }
        notifier.send(
                who,
                PlayerstateMessageKey.PWEATHER_SET,
                Map.of("weather", weather.name().toLowerCase(Locale.ROOT)));
    }
}
