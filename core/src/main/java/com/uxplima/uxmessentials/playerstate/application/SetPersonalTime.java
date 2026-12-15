package com.uxplima.uxmessentials.playerstate.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.port.PlayerEffects;
import com.uxplima.uxmessentials.playerstate.domain.PersonalTime;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class SetPersonalTime {

    private final PlayerEffects effects;
    private final Notifier notifier;

    public SetPersonalTime(PlayerEffects effects, Notifier notifier) {
        this.effects = Objects.requireNonNull(effects, "effects");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void apply(PlayerRef who, PersonalTime time) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(time, "time");
        effects.applyTime(who, time);
        if (time.reset()) {
            notifier.send(who, PlayerstateMessageKey.PTIME_RESET);
            return;
        }
        notifier.send(who, PlayerstateMessageKey.PTIME_SET, Map.of("ticks", Long.toString(time.ticks())));
    }
}
