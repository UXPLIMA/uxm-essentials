package com.uxplima.uxmessentials.shared.application.settings;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;

public final class HeldPlayerState<V> implements HeldSettings {

    public interface Storage<V> {

        V read(UUID player);

        void write(UUID player, V before, V after);
    }

    private static final int READ_ATTEMPTS = 3;

    private final String kind;
    private final Storage<V> storage;
    private final V empty;
    private final Scheduler scheduler;
    private final Logger log;
    private final Consumer<UUID> written;
    private final Consumer<UUID> read;
    private final ConcurrentHashMap<UUID, V> held = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, V> stored = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, V> unwritten = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, V> unsettled = new ConcurrentHashMap<>();
    private final Set<UUID> writing = ConcurrentHashMap.newKeySet();
    private final ConcurrentHashMap<UUID, Long> changedAt = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Long> announcedAt = new ConcurrentHashMap<>();
    private final AtomicLong changes = new AtomicLong();

    public HeldPlayerState(
            String kind, Storage<V> storage, V empty, Scheduler scheduler, Logger log, Consumer<UUID> written) {
        this(kind, storage, empty, scheduler, log, written, player -> {});
    }

    public HeldPlayerState(
            String kind,
            Storage<V> storage,
            V empty,
            Scheduler scheduler,
            Logger log,
            Consumer<UUID> written,
            Consumer<UUID> read) {
        this.kind = Objects.requireNonNull(kind, "kind");
        this.storage = Objects.requireNonNull(storage, "storage");
        this.empty = Objects.requireNonNull(empty, "empty");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.written = Objects.requireNonNull(written, "written");
        this.read = Objects.requireNonNull(read, "read");
    }

    public V get(UUID player) {
        return held.getOrDefault(Objects.requireNonNull(player, "player"), empty);
    }

    public Optional<V> stored(UUID player) {
        return Optional.ofNullable(stored.get(Objects.requireNonNull(player, "player")));
    }

    public Map<UUID, V> all() {
        return Map.copyOf(held);
    }

    @Override
    public boolean holds(UUID player) {
        return held.containsKey(Objects.requireNonNull(player, "player"));
    }

    public Optional<V> update(UUID player, UnaryOperator<V> change) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(change, "change");
        V next = held.computeIfPresent(player, (id, current) -> change.apply(current));
        if (next == null) {
            return Optional.empty();
        }
        changed(player, next);
        return Optional.of(next);
    }

    public void set(UUID player, V state) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(state, "state");
        held.put(player, state);
        changed(player, state);
    }

    private void changed(UUID player, V next) {
        changedAt.put(player, changes.incrementAndGet());
        unsettled.put(player, next);
        unwritten.put(player, next);
        flush(player);
    }

    @Override
    public void load(UUID player) {
        Objects.requireNonNull(player, "player");
        announcedAt.putIfAbsent(player, 0L);
        try {
            for (int attempt = 0; attempt < READ_ATTEMPTS; attempt++) {
                long announced = announcedAt.getOrDefault(player, 0L);
                if (readOnce(player) && announcedAt.getOrDefault(player, 0L) == announced) {
                    return;
                }
            }
        } finally {
            announcedAt.remove(player);
        }
    }

    private boolean readOnce(UUID player) {
        long before = changedAt.getOrDefault(player, 0L);
        V row;
        try {
            row = storage.read(player);
        } catch (RuntimeException unreachable) {
            log.warn(
                    "event=player_state_read_failed kind={} player={} reason={}; changes wait for the next login",
                    kind,
                    player,
                    String.valueOf(unreachable.getMessage()));
            return true;
        }
        boolean[] settled = {true};
        boolean[] taken = {false};
        held.compute(player, (id, current) -> {
            if (!behind(player, before)) {
                stored.put(player, row);
                taken[0] = true;
                return row;
            }
            V newer = current != null ? current : unsettled.get(player);
            settled[0] = newer != null;
            return newer;
        });
        if (taken[0]) {
            read.accept(player);
        }
        return settled[0];
    }

    @Override
    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        held.remove(player);
        if (!pending(player)) {
            stored.remove(player);
            changedAt.remove(player);
        }
    }

    @Override
    public void refresh(UUID player) {
        Objects.requireNonNull(player, "player");
        announcedAt.computeIfPresent(player, (id, count) -> count + 1);
        if (held.containsKey(player)) {
            scheduler.async(() -> {
                if (held.containsKey(player)) {
                    readOnce(player);
                }
            });
        }
    }

    private boolean behind(UUID player, long before) {
        return pending(player) || changedAt.getOrDefault(player, 0L) != before;
    }

    private boolean pending(UUID player) {
        return unsettled.containsKey(player) || unwritten.containsKey(player) || writing.contains(player);
    }

    private void flush(UUID player) {
        if (writing.add(player)) {
            scheduler.async(() -> drain(player));
        }
    }

    private void drain(UUID player) {
        try {
            V next;
            while ((next = unwritten.remove(player)) != null) {
                write(player, next);
            }
        } finally {
            writing.remove(player);
        }
        if (unwritten.containsKey(player)) {
            flush(player);
        } else if (!held.containsKey(player) && !pending(player)) {
            stored.remove(player);
            changedAt.remove(player);
        }
    }

    private void write(UUID player, V state) {
        try {
            storage.write(player, stored.getOrDefault(player, empty), state);
        } catch (RuntimeException failure) {
            unsettled.remove(player, state);
            log.warn(
                    "event=player_state_write_failed kind={} player={} reason={}; the change holds on this server"
                            + " until the player leaves",
                    kind,
                    player,
                    String.valueOf(failure.getMessage()));
            return;
        }
        stored.put(player, state);
        unsettled.remove(player, state);
        written.accept(player);
    }
}
