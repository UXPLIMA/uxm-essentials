package com.uxplima.uxmessentials.communication.domain;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.uxmessentials.shared.display.BroadcastChannel;
import com.uxplima.uxmessentials.shared.display.DisplayCondition;

public record Announcement(
        String id,
        List<String> lines,
        DisplayCondition condition,
        Optional<Duration> intervalOverride,
        Set<BroadcastChannel> channels,
        Optional<String> sound,
        boolean centered) {

    public Announcement {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("announcement id must not be blank");
        }
        lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("announcement '" + id + "' must declare at least one line");
        }
        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(intervalOverride, "intervalOverride");
        Objects.requireNonNull(sound, "sound");
        Set<BroadcastChannel> requested = Set.copyOf(Objects.requireNonNull(channels, "channels"));
        channels = requested.isEmpty() ? Set.of(BroadcastChannel.CHAT) : requested;
    }
}
