package com.uxplima.uxmessentials.discord;

import java.util.Objects;
import java.util.Optional;

public record Notification(EventCategory category, String message, Optional<Long> amount) {

    public Notification {
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(amount, "amount");
    }

    public static Notification audit(String message) {
        return new Notification(EventCategory.AUDIT, message, Optional.empty());
    }

    public static Notification economy(String message, long amount) {
        return new Notification(EventCategory.ECONOMY, message, Optional.of(amount));
    }
}
