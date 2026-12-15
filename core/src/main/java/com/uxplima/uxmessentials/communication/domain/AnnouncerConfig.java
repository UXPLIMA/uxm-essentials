package com.uxplima.uxmessentials.communication.domain;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

public record AnnouncerConfig(
        Duration defaultInterval, int minOnlinePlayers, Ordering ordering, List<Announcement> announcements) {

    public AnnouncerConfig {
        Objects.requireNonNull(defaultInterval, "defaultInterval");
        Objects.requireNonNull(ordering, "ordering");
        announcements = List.copyOf(Objects.requireNonNull(announcements, "announcements"));
        if (defaultInterval.isZero() || defaultInterval.isNegative()) {
            throw new IllegalArgumentException("announcer default interval must be positive: " + defaultInterval);
        }
        if (minOnlinePlayers < 0) {
            throw new IllegalArgumentException("minOnlinePlayers must not be negative: " + minOnlinePlayers);
        }
    }

    public static AnnouncerConfig empty() {
        return new AnnouncerConfig(Duration.ofMinutes(1), 0, Ordering.SEQUENTIAL, List.of());
    }

    public boolean hasAnnouncements() {
        return !announcements.isEmpty();
    }

    public int announcementCount() {
        return announcements.size();
    }

    public boolean shouldFire(int onlinePlayers) {
        if (onlinePlayers < 0) {
            throw new IllegalArgumentException("onlinePlayers must not be negative: " + onlinePlayers);
        }
        return hasAnnouncements() && onlinePlayers >= minOnlinePlayers;
    }

    public Announcement announcementAt(int index) {
        Objects.checkIndex(index, announcements.size());
        return announcements.get(index);
    }

    public AnnouncerConfig rotating() {
        List<Announcement> withoutOverride = announcements.stream()
                .filter(announcement -> announcement.intervalOverride().isEmpty())
                .toList();
        return new AnnouncerConfig(defaultInterval, minOnlinePlayers, ordering, withoutOverride);
    }
}
