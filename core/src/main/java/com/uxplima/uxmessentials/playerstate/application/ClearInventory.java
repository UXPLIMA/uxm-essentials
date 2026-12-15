package com.uxplima.uxmessentials.playerstate.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.playerstate.application.port.ClearInventoryPreferences;
import com.uxplima.uxmessentials.playerstate.application.port.PlayerEffects;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ClearInventory {

    static final Duration CONFIRM_WINDOW = Duration.ofSeconds(15);

    private final PlayerEffects effects;
    private final Notifier notifier;
    private final ClearInventoryPreferences preferences;
    private final Clock clock;
    private final ConcurrentHashMap<UUID, Instant> pendingUntil = new ConcurrentHashMap<>();

    public ClearInventory(
            PlayerEffects effects, Notifier notifier, ClearInventoryPreferences preferences, Clock clock) {
        this.effects = Objects.requireNonNull(effects, "effects");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.preferences = Objects.requireNonNull(preferences, "preferences");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void clear(PlayerRef who) {
        clearFor(who, who);
    }

    public void clearFor(PlayerRef actor, PlayerRef subject) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(subject, "subject");
        if (actor.equals(subject) && requiresConfirmation(actor)) {
            return;
        }
        effects.clearInventory(subject);
        if (actor.equals(subject)) {
            notifier.send(actor, PlayerstateMessageKey.INVENTORY_CLEARED);
            return;
        }
        notifier.send(actor, PlayerstateMessageKey.INVENTORY_CLEARED_OTHER, Map.of("player", subject.name()));
        notifier.send(subject, PlayerstateMessageKey.INVENTORY_CLEARED);
    }

    private boolean requiresConfirmation(PlayerRef who) {
        if (!preferences.confirmEnabled(who)) {
            return false;
        }
        Instant now = clock.instant();
        Instant deadline = pendingUntil.remove(who.uuid());
        if (deadline != null && now.isBefore(deadline)) {
            return false;
        }
        pendingUntil.put(who.uuid(), now.plus(CONFIRM_WINDOW));
        notifier.send(who, PlayerstateMessageKey.INVENTORY_CLEAR_CONFIRM);
        return true;
    }
}
