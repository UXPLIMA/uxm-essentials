package com.uxplima.uxmessentials.moderation.domain;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class WarnEscalation {

    public static final WarnEscalation NONE = new WarnEscalation(List.of());

    private final List<EscalationStep> steps;

    public WarnEscalation(List<EscalationStep> steps) {
        Objects.requireNonNull(steps, "steps");
        this.steps = List.copyOf(steps);
    }

    public Optional<EscalationStep> stepFor(int newWarnCount) {
        return steps.stream().filter(step -> step.atCount() == newWarnCount).findFirst();
    }

    public List<EscalationStep> steps() {
        return steps;
    }

    public enum EscalationAction {
        MUTE,
        TEMPMUTE,
        KICK,
        TEMPBAN,
        BAN
    }

    public record EscalationStep(int atCount, EscalationAction action, Optional<Duration> duration) {

        public EscalationStep {
            Objects.requireNonNull(action, "action");
            Objects.requireNonNull(duration, "duration");
            if (atCount < 1) {
                throw new IllegalArgumentException("atCount must be at least 1: " + atCount);
            }
            boolean timed = action == EscalationAction.TEMPMUTE || action == EscalationAction.TEMPBAN;
            if (timed && duration.isEmpty()) {
                throw new IllegalArgumentException(action + " escalation requires a duration");
            }
        }
    }
}
