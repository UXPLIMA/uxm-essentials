package com.uxplima.uxmessentials.playerstate.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.port.PlayerEffects;
import com.uxplima.uxmessentials.playerstate.domain.FoodLevel;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class SetFoodLevel {

    private final PlayerEffects effects;
    private final Notifier notifier;

    public SetFoodLevel(PlayerEffects effects, Notifier notifier) {
        this.effects = Objects.requireNonNull(effects, "effects");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void set(PlayerRef who, FoodLevel food) {
        setFor(who, who, food);
    }

    public void setFor(PlayerRef actor, PlayerRef subject, FoodLevel food) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(food, "food");
        effects.setFoodLevel(subject, food);
        String amount = Integer.toString(food.value());
        if (actor.equals(subject)) {
            notifier.send(actor, PlayerstateMessageKey.FOOD_SET, Map.of("amount", amount));
            return;
        }
        notifier.send(actor, PlayerstateMessageKey.FOOD_SET_OTHER, Map.of("amount", amount, "player", subject.name()));
        notifier.send(subject, PlayerstateMessageKey.FOOD_SET, Map.of("amount", amount));
    }
}
