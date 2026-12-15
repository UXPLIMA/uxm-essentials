package com.uxplima.uxmessentials.communication.application;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.communication.application.port.RandomSource;
import com.uxplima.uxmessentials.communication.domain.Announcement;
import com.uxplima.uxmessentials.communication.domain.AnnouncerConfig;
import com.uxplima.uxmessentials.communication.domain.AnnouncerCursor;

public final class NextAnnouncement {

    private final Supplier<AnnouncerConfig> config;
    private final RandomSource random;
    private final AtomicReference<AnnouncerCursor> cursor = new AtomicReference<>(AnnouncerCursor.start());

    public NextAnnouncement(Supplier<AnnouncerConfig> config, RandomSource random) {
        this.config = Objects.requireNonNull(config, "config");
        this.random = Objects.requireNonNull(random, "random");
    }

    public Optional<Announcement> pick(int onlinePlayers) {
        return pick(current(), onlinePlayers);
    }

    public AnnouncerConfig current() {
        return Objects.requireNonNull(config.get(), "config");
    }

    public Optional<Announcement> pick(AnnouncerConfig current, int onlinePlayers) {
        Objects.requireNonNull(current, "current");
        if (!current.shouldFire(onlinePlayers)) {
            return Optional.empty();
        }
        AnnouncerCursor position = Objects.requireNonNull(cursor.get(), "cursor");
        AnnouncerCursor.Selection selection =
                position.advance(current.announcementCount(), current.ordering(), random::nextBounded);
        cursor.set(selection.cursor());
        return Optional.of(current.announcementAt(selection.index()));
    }

    public void reset() {
        cursor.set(AnnouncerCursor.start());
    }
}
