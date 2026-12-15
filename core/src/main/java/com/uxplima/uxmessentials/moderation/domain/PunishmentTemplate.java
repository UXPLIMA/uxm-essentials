package com.uxplima.uxmessentials.moderation.domain;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

public record PunishmentTemplate(String name, String reason, Optional<Duration> duration) {

    public PunishmentTemplate {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(duration, "duration");
        if (name.isBlank()) {
            throw new IllegalArgumentException("template name must not be blank");
        }
        if (reason.isBlank()) {
            throw new IllegalArgumentException("template reason must not be blank");
        }
    }

    public static PunishmentTemplate permanent(String name, String reason) {
        return new PunishmentTemplate(name, reason, Optional.empty());
    }

    public static PunishmentTemplate timed(String name, String reason, Duration span) {
        return new PunishmentTemplate(name, reason, Optional.of(span));
    }
}
