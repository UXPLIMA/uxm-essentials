package com.uxplima.uxmessentials.tablist.domain;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public record TablistContent(
        List<String> header, List<String> footer, Duration refreshInterval, Set<String> worldBlacklist) {

    private static final Duration DEFAULT_INTERVAL = Duration.ofSeconds(1L);

    public TablistContent {
        Objects.requireNonNull(header, "header");
        Objects.requireNonNull(footer, "footer");
        Objects.requireNonNull(refreshInterval, "refreshInterval");
        Objects.requireNonNull(worldBlacklist, "worldBlacklist");
        if (refreshInterval.isZero() || refreshInterval.isNegative()) {
            throw new IllegalArgumentException("refresh interval must be positive, got " + refreshInterval);
        }
        header = List.copyOf(header);
        footer = List.copyOf(footer);
        worldBlacklist = Set.copyOf(worldBlacklist);
    }

    public static TablistContent inert() {
        return new TablistContent(List.of(), List.of(), DEFAULT_INTERVAL, Set.of());
    }

    public boolean suppressedIn(String worldName) {
        Objects.requireNonNull(worldName, "worldName");
        return worldBlacklist.contains(worldName);
    }

    public boolean isBlank() {
        return header.isEmpty() && footer.isEmpty();
    }
}
