package com.uxplima.uxmessentials.discord;

import java.util.Optional;

public enum EventCategory {
    AUDIT("audit"),

    ECONOMY("economy");

    private final String configKey;

    EventCategory(String configKey) {
        this.configKey = configKey;
    }

    public String configKey() {
        return configKey;
    }

    public static Optional<EventCategory> fromConfigKey(String key) {
        for (EventCategory category : values()) {
            if (category.configKey.equals(key)) {
                return Optional.of(category);
            }
        }
        return Optional.empty();
    }
}
