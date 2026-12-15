package com.uxplima.uxmessentials.vanish.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.vanish.application.port.NetworkVanishStore;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;

public final class NetworkVanishRoster implements NetworkVanishStore {

    private record Entry(
            String origin, long run, String name, VanishLevel level, Instant seen, Optional<Instant> departed) {}

    private record Source(UUID player, String origin) {}

    private record Newest(long run, long sequence) {}

    private final ConcurrentHashMap<UUID, Entry> entries = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Set<Long>> endedRuns = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> currentRun = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Source, Newest> newest = new ConcurrentHashMap<>();
    private final Object writes = new Object();
    private final NetworkPresence presence;
    private final Clock clock;
    private final Duration hopWindow;

    public NetworkVanishRoster(NetworkPresence presence, Clock clock, Duration hopWindow) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.hopWindow = Objects.requireNonNull(hopWindow, "hopWindow");
    }

    @Override
    public boolean apply(String origin, long run, long sequence, VanishSync change) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(change, "change");
        synchronized (writes) {
            if (ended(origin, run) || !newer(change.player(), origin, run, sequence)) {
                return false;
            }
            if (change.vanished()) {
                entries.put(
                        change.player(),
                        new Entry(origin, run, change.playerName(), change.level(), clock.instant(), Optional.empty()));
            } else {
                entries.remove(change.player());
            }
            return true;
        }
    }

    @Override
    public void depart(String origin, long run, long sequence, UUID player) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(player, "player");
        synchronized (writes) {
            if (newer(player, origin, run, sequence)) {
                markDeparted(origin, player);
            }
        }
    }

    private void markDeparted(String origin, UUID player) {
        Instant now = clock.instant();
        entries.computeIfPresent(
                player,
                (id, entry) -> entry.origin().equals(origin) && entry.departed().isEmpty()
                        ? new Entry(
                                entry.origin(),
                                entry.run(),
                                entry.name(),
                                entry.level(),
                                entry.seen(),
                                Optional.of(now))
                        : entry);
    }

    @Override
    public void heartbeat(String origin, long run, boolean newRun) {
        Objects.requireNonNull(origin, "origin");
        synchronized (writes) {
            beat(origin, run, newRun);
        }
    }

    private void beat(String origin, long run, boolean newRun) {
        Long before = currentRun.put(origin, run);
        if (!newRun) {
            return;
        }
        Set<Long> ended = endedRuns.computeIfAbsent(origin, key -> ConcurrentHashMap.newKeySet());
        if (before != null && before != run && before != UNKNOWN_RUN) {
            ended.add(before);
        }
        entries.forEach((id, entry) -> {
            if (entry.origin().equals(origin) && entry.run() != run) {
                if (entry.run() != UNKNOWN_RUN) {
                    ended.add(entry.run());
                }
                entries.remove(id, entry);
            }
        });
        newest.entrySet()
                .removeIf(last ->
                        last.getKey().origin().equals(origin) && last.getValue().run() != run);
    }

    @Override
    public Optional<VanishLevel> levelOf(UUID who) {
        return current(who).map(Entry::level);
    }

    @Override
    public Optional<String> nameOf(UUID who) {
        return current(who).filter(entry -> entry.departed().isEmpty()).map(Entry::name);
    }

    @Override
    public Map<UUID, VanishLevel> levels() {
        Map<UUID, VanishLevel> copy = new HashMap<>();
        entries.forEach((id, entry) -> {
            if (!counts(entry)) {
                entries.remove(id, entry);
            } else if (entry.departed().isEmpty()) {
                copy.put(id, entry.level());
            }
        });
        return Map.copyOf(copy);
    }

    @Override
    public void clear() {
        synchronized (writes) {
            entries.clear();
            endedRuns.clear();
            currentRun.clear();
            newest.clear();
        }
    }

    private boolean newer(UUID player, String origin, long run, long sequence) {
        if (run == UNKNOWN_RUN || sequence == UNKNOWN_SEQUENCE) {
            return true;
        }
        Source source = new Source(player, origin);
        Newest last = newest.get(source);
        if (last != null && last.run() == run && last.sequence() >= sequence) {
            return false;
        }
        newest.put(source, new Newest(run, sequence));
        return true;
    }

    private boolean ended(String origin, long run) {
        if (run == UNKNOWN_RUN) {
            return false;
        }
        Set<Long> runs = endedRuns.get(origin);
        return runs != null && runs.contains(run);
    }

    private Optional<Entry> current(UUID who) {
        Objects.requireNonNull(who, "who");
        Entry entry = entries.get(who);
        if (entry == null) {
            return Optional.empty();
        }
        if (counts(entry)) {
            return Optional.of(entry);
        }
        entries.remove(who, entry);
        return Optional.empty();
    }

    private boolean counts(Entry entry) {
        Instant now = clock.instant();
        Optional<Instant> departed = entry.departed();
        if (departed.isPresent()) {
            return !now.isAfter(departed.get().plus(hopWindow));
        }
        return presence.isLive(entry.origin()) || !now.isAfter(entry.seen().plus(hopWindow));
    }
}
