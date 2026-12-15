package com.uxplima.uxmessentials.discord;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record DiscordConfig(
        boolean enabled, String token, Map<EventCategory, String> channels, long minEcoNotify, int maxPerMinute) {

    public DiscordConfig {
        Objects.requireNonNull(token, "token");
        channels = Map.copyOf(Objects.requireNonNull(channels, "channels"));
        if (minEcoNotify < 0) {
            throw new IllegalArgumentException("minEcoNotify must be >= 0");
        }
        if (maxPerMinute <= 0) {
            throw new IllegalArgumentException("maxPerMinute must be > 0");
        }
    }

    public boolean shouldConnect() {
        return enabled && !token.isBlank() && !channels.isEmpty();
    }

    public Optional<String> channelFor(EventCategory category) {
        Objects.requireNonNull(category, "category");
        return Optional.ofNullable(channels.get(category));
    }
}
