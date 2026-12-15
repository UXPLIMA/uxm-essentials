package com.uxplima.uxmessentials.playerstate.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.port.PlayerEffects;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ToggleNightVision {

    private final PlayerEffects effects;
    private final Notifier notifier;

    public ToggleNightVision(PlayerEffects effects, Notifier notifier) {
        this.effects = Objects.requireNonNull(effects, "effects");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public boolean toggle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return toggleFor(who, who);
    }

    public boolean toggleFor(PlayerRef actor, PlayerRef subject) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(subject, "subject");
        boolean enabled = effects.toggleNightVision(subject);
        if (actor.equals(subject)) {
            notifier.send(
                    actor, enabled ? PlayerstateMessageKey.NIGHTVISION_ON : PlayerstateMessageKey.NIGHTVISION_OFF);
            return enabled;
        }
        notifier.send(
                actor,
                enabled ? PlayerstateMessageKey.NIGHTVISION_ON_OTHER : PlayerstateMessageKey.NIGHTVISION_OFF_OTHER,
                Map.of("player", subject.name()));
        notifier.send(subject, enabled ? PlayerstateMessageKey.NIGHTVISION_ON : PlayerstateMessageKey.NIGHTVISION_OFF);
        return enabled;
    }
}
