package com.uxplima.uxmessentials.playerstate.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.port.PlayerEffects;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class Extinguish {

    private final PlayerEffects effects;
    private final Notifier notifier;

    public Extinguish(PlayerEffects effects, Notifier notifier) {
        this.effects = Objects.requireNonNull(effects, "effects");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void extinguish(PlayerRef who) {
        extinguishFor(who, who);
    }

    public void extinguishFor(PlayerRef actor, PlayerRef subject) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(subject, "subject");
        effects.extinguish(subject);
        if (actor.equals(subject)) {
            notifier.send(actor, PlayerstateMessageKey.EXTINGUISHED);
            return;
        }
        notifier.send(actor, PlayerstateMessageKey.EXTINGUISHED_OTHER, Map.of("player", subject.name()));
        notifier.send(subject, PlayerstateMessageKey.EXTINGUISHED);
    }
}
