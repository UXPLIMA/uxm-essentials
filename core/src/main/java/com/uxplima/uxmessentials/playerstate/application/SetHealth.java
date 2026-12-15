package com.uxplima.uxmessentials.playerstate.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.port.PlayerEffects;
import com.uxplima.uxmessentials.playerstate.domain.HealthLevel;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class SetHealth {

    private final PlayerEffects effects;
    private final Notifier notifier;

    public SetHealth(PlayerEffects effects, Notifier notifier) {
        this.effects = Objects.requireNonNull(effects, "effects");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void set(PlayerRef who, HealthLevel value) {
        setFor(who, who, value);
    }

    public void setFor(PlayerRef actor, PlayerRef subject, HealthLevel value) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(value, "value");
        effects.setHealth(subject, value);
        String amount = String.valueOf((int) Math.round(value.value()));
        if (actor.equals(subject)) {
            notifier.send(actor, PlayerstateMessageKey.HEALTH_SET, Map.of("amount", amount));
            return;
        }
        notifier.send(
                actor, PlayerstateMessageKey.HEALTH_SET_OTHER, Map.of("amount", amount, "player", subject.name()));
        notifier.send(subject, PlayerstateMessageKey.HEALTH_SET, Map.of("amount", amount));
    }
}
