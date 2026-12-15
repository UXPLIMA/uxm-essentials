package com.uxplima.uxmessentials.guard.domain;

import java.util.Objects;

public record Rule(ActionId action, Target target, Effect effect) {

    public Rule {
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(effect, "effect");
    }

    public boolean sameSlot(Rule other) {
        return action.equals(other.action) && target.equals(other.target);
    }

    @Override
    public String toString() {
        return action + " " + target.text() + " " + effect.word();
    }
}
