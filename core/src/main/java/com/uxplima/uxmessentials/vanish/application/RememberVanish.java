package com.uxplima.uxmessentials.vanish.application;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.vanish.application.port.VanishRecords;
import com.uxplima.uxmessentials.vanish.domain.StoredVanish;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;

public final class RememberVanish {

    private final VanishRecords records;
    private final String server;
    private final Scheduler scheduler;
    private final Clock clock;
    private final Logger log;
    private final Set<UUID> changedHere = ConcurrentHashMap.newKeySet();

    public RememberVanish(VanishRecords records, String server, Scheduler scheduler, Clock clock, Logger log) {
        this.records = Objects.requireNonNull(records, "records");
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.log = Objects.requireNonNull(log, "log");
    }

    public void vanished(UUID who, VanishLevel level) {
        save(who, StoredVanish.vanished(level, server, clock.instant()));
    }

    public void revealed(UUID who) {
        save(who, StoredVanish.visible(clock.instant()));
    }

    public void departed(UUID who) {
        Objects.requireNonNull(who, "who");
        Instant at = clock.instant();
        run(who, "departure", () -> records.markDeparted(who, server, at));
    }

    public void arrived(UUID who) {
        Objects.requireNonNull(who, "who");
        Instant at = clock.instant();
        run(who, "arrival", () -> records.markArrived(who, server, at));
    }

    public void refresh(Collection<UUID> online) {
        Objects.requireNonNull(online, "online");
        if (online.isEmpty()) {
            return;
        }
        Set<UUID> players = Set.copyOf(online);
        Instant at = clock.instant();
        scheduler.async(() -> {
            try {
                records.touch(players, server, at);
            } catch (RuntimeException failed) {
                log.warn(
                        "event=vanish_write_failed kind=sighting players={} reason={}",
                        players.size(),
                        failed.toString());
            }
        });
    }

    public void releaseOrphans() {
        Instant startedAt = clock.instant();
        scheduler.async(() -> release("start", () -> records.releaseStale(server, startedAt)));
    }

    public void releaseAllNow() {
        Instant at = clock.instant();
        release("stop", () -> records.releaseHeld(server, at));
    }

    public void clearStored(UUID who) {
        Objects.requireNonNull(who, "who");
        StoredVanish visible = StoredVanish.visible(clock.instant());
        run(who, "clear", () -> records.save(who, visible));
    }

    public Optional<StoredVanish> load(UUID who) {
        Objects.requireNonNull(who, "who");
        return records.find(who);
    }

    public boolean changedHere(UUID who) {
        Objects.requireNonNull(who, "who");
        return changedHere.contains(who);
    }

    public void forget(UUID who) {
        Objects.requireNonNull(who, "who");
        changedHere.remove(who);
    }

    private void release(String when, Runnable write) {
        try {
            write.run();
        } catch (RuntimeException failed) {
            log.warn(
                    "event=vanish_write_failed kind=release when={} server={} reason={}",
                    when,
                    server,
                    failed.toString());
        }
    }

    private void save(UUID who, StoredVanish state) {
        Objects.requireNonNull(who, "who");
        changedHere.add(who);
        run(who, "save", () -> records.save(who, state));
    }

    private void run(UUID who, String what, Runnable write) {
        scheduler.async(() -> {
            try {
                write.run();
            } catch (RuntimeException failed) {
                log.warn("event=vanish_write_failed kind={} player={} reason={}", what, who, failed.toString());
            }
        });
    }
}
