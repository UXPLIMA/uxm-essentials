package com.uxplima.uxmessentials.skin.adapter.outbound;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SkinFolderNames {

    private static final Duration STALE_AFTER = Duration.ofSeconds(30);

    private static final String EXTENSION = ".png";

    private final Path folder;
    private final Scheduler scheduler;
    private final Logger log;
    private final Clock clock;
    private volatile List<String> names = List.of();

    private volatile Instant readAt = Instant.EPOCH;

    private final AtomicBoolean reading = new AtomicBoolean();

    public SkinFolderNames(Path folder, Scheduler scheduler, Logger log, Clock clock) {
        this.folder = Objects.requireNonNull(folder, "folder").toAbsolutePath().normalize();
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Collection<String> get() {
        if (stale() && reading.compareAndSet(false, true)) {
            scheduler.async(this::reread);
        }
        return names;
    }

    private boolean stale() {
        return Duration.between(readAt, clock.instant()).compareTo(STALE_AFTER) >= 0;
    }

    private void reread() {
        try {
            if (!Files.isDirectory(folder)) {
                names = List.of();
                return;
            }
            try (Stream<Path> files = Files.list(folder)) {
                names = files.filter(Files::isRegularFile)
                        .map(file -> file.getFileName().toString())
                        .filter(name -> name.endsWith(EXTENSION))
                        .map(name -> name.substring(0, name.length() - EXTENSION.length()))
                        .sorted()
                        .toList();
            }
        } catch (IOException failure) {
            log.warn("skin: could not list the skin folder {}: {}", folder, failure.toString());
        } finally {
            readAt = clock.instant();
            reading.set(false);
        }
    }
}
