package com.uxplima.uxmessentials.communication.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

import com.uxplima.uxmessentials.shared.display.BroadcastChannel;
import com.uxplima.uxmessentials.shared.display.ConditionParser;

public record StoredAnnouncement(
        String id,
        List<String> lines,
        Set<BroadcastChannel> channels,
        boolean enabled,
        String condition,
        Optional<String> sound,
        OptionalLong intervalSeconds) {

    public StoredAnnouncement {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("announcement id must not be blank");
        }
        lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("stored announcement '" + id + "' must declare at least one line");
        }
        Set<BroadcastChannel> requested = Set.copyOf(Objects.requireNonNull(channels, "channels"));
        channels = requested.isEmpty() ? Set.of(BroadcastChannel.CHAT) : requested;
        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(sound, "sound");
        Objects.requireNonNull(intervalSeconds, "intervalSeconds");
    }

    public static StoredAnnouncement fresh(String id, String firstLine) {
        Objects.requireNonNull(firstLine, "firstLine");
        String line = firstLine.isBlank() ? " " : firstLine;
        return new StoredAnnouncement(
                id, List.of(line), Set.of(BroadcastChannel.CHAT), true, "", Optional.empty(), OptionalLong.empty());
    }

    public StoredAnnouncement withEnabled(boolean value) {
        return new StoredAnnouncement(id, lines, channels, value, condition, sound, intervalSeconds);
    }

    public StoredAnnouncement withLines(List<String> value) {
        return new StoredAnnouncement(id, value, channels, enabled, condition, sound, intervalSeconds);
    }

    public StoredAnnouncement withChannels(Set<BroadcastChannel> value) {
        return new StoredAnnouncement(id, lines, value, enabled, condition, sound, intervalSeconds);
    }

    public StoredAnnouncement withCondition(String value) {
        return new StoredAnnouncement(id, lines, channels, enabled, value, sound, intervalSeconds);
    }

    public Announcement toAnnouncement() {
        Optional<java.time.Duration> override = intervalSeconds.stream()
                .filter(seconds -> seconds > 0)
                .mapToObj(java.time.Duration::ofSeconds)
                .findFirst();
        return new Announcement(id, lines, ConditionParser.parse(condition), override, channels, sound, false);
    }
}
