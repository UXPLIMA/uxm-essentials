package com.uxplima.uxmessentials.communication.adapter.outbound;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.communication.application.NextAnnouncement;
import com.uxplima.uxmessentials.communication.domain.Announcement;
import com.uxplima.uxmessentials.communication.domain.AnnouncerConfig;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AnnouncerTask {

    private final Scheduler scheduler;
    private final NextAnnouncement nextAnnouncement;
    private final BukkitAnnouncerBroadcaster broadcaster;
    private final Supplier<AnnouncerConfig> config;
    private final BooleanSupplier running;
    private final BooleanSupplier leftToChat;

    private final List<OverrideLoop> overrideLoops = new ArrayList<>();

    public AnnouncerTask(
            Scheduler scheduler,
            NextAnnouncement nextAnnouncement,
            BukkitAnnouncerBroadcaster broadcaster,
            Supplier<AnnouncerConfig> config,
            BooleanSupplier running,
            BooleanSupplier leftToChat) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.nextAnnouncement = Objects.requireNonNull(nextAnnouncement, "nextAnnouncement");
        this.broadcaster = Objects.requireNonNull(broadcaster, "broadcaster");
        this.config = Objects.requireNonNull(config, "config");
        this.running = Objects.requireNonNull(running, "running");
        this.leftToChat = Objects.requireNonNull(leftToChat, "leftToChat");
    }

    public void start() {
        scheduleDefaultRotation();
        rearmOverrides();
    }

    public void rearmOverrides() {
        synchronized (overrideLoops) {
            cancelOverrideLoops();
            if (!running.getAsBoolean()) {
                return;
            }
            for (Announcement announcement : config.get().announcements()) {
                announcement.intervalOverride().ifPresent(interval -> armOverrideLoop(announcement.id(), interval));
            }
        }
    }

    public void stop() {
        synchronized (overrideLoops) {
            cancelOverrideLoops();
        }
    }

    private void cancelOverrideLoops() {
        for (OverrideLoop loop : overrideLoops) {
            loop.cancel();
        }
        overrideLoops.clear();
    }

    private void armOverrideLoop(String id, Duration interval) {
        OverrideLoop loop = new OverrideLoop(id);
        overrideLoops.add(loop);
        scheduleOverride(loop, interval);
    }

    private void scheduleDefaultRotation() {
        if (!running.getAsBoolean()) {
            return;
        }
        Duration interval = config.get().defaultInterval();
        scheduler.asyncAfter(interval, this::tickDefaultRotation);
    }

    private void tickDefaultRotation() {
        if (!running.getAsBoolean()) {
            return;
        }
        AnnouncerConfig rotating = nextAnnouncement.current();
        if (!leftToChat.getAsBoolean()) {
            broadcaster.withOnlineCount(
                    count -> nextAnnouncement.pick(rotating, count).ifPresent(broadcaster::broadcast));
        }
        scheduleDefaultRotation();
    }

    private void scheduleOverride(OverrideLoop loop, Duration interval) {
        if (!running.getAsBoolean() || loop.cancelled()) {
            return;
        }
        scheduler.asyncAfter(interval, () -> tickOverride(loop));
    }

    private void tickOverride(OverrideLoop loop) {
        if (!running.getAsBoolean() || loop.cancelled()) {
            return;
        }
        AnnouncerConfig live = config.get();
        Optional<Announcement> current = find(live, loop.id());
        if (current.isEmpty() || current.get().intervalOverride().isEmpty()) {
            return;
        }
        Announcement announcement = current.get();
        broadcaster.withOnlineCount(count -> {
            if (live.shouldFire(count) && !leftToChat.getAsBoolean()) {
                broadcaster.broadcast(announcement);
            }
        });
        scheduleOverride(loop, announcement.intervalOverride().orElseThrow());
    }

    private static Optional<Announcement> find(AnnouncerConfig config, String id) {
        return config.announcements().stream()
                .filter(announcement -> announcement.id().equals(id))
                .findFirst();
    }

    private static final class OverrideLoop {

        private final String id;
        private final AtomicBoolean cancelled = new AtomicBoolean(false);

        OverrideLoop(String id) {
            this.id = id;
        }

        String id() {
            return id;
        }

        boolean cancelled() {
            return cancelled.get();
        }

        void cancel() {
            cancelled.set(true);
        }
    }
}
