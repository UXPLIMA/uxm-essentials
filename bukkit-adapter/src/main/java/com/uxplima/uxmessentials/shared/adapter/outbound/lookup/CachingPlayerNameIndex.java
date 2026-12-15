package com.uxplima.uxmessentials.shared.adapter.outbound.lookup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.LongSupplier;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerNameIndex;
import com.uxplima.uxmessentials.shared.application.port.PlayerNameRepository;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerName;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class CachingPlayerNameIndex implements PlayerNameIndex {

    private static final int STORED_HOLDERS = 32;

    private static final long LEARNED_STANDS_MILLIS = 30_000L;
    private static final long CONFIRMED_FOR_MILLIS = 5_000L;
    private static final int CONFIRMED_NAMES = 1_024;
    private static final long WARN_EVERY_MILLIS = 60_000L;

    private static final long NEVER = Long.MIN_VALUE;

    private final Object lock = new Object();
    private final LinkedHashMap<UUID, PlayerName> byAccount = new LinkedHashMap<>();
    private final Map<String, Set<UUID>> byLowerName = new HashMap<>();
    private final Set<String> sharedNames = ConcurrentHashMap.newKeySet();
    private volatile boolean warmed;

    private volatile int limit = Integer.MAX_VALUE;

    private final AtomicReference<@Nullable PlayerNameRepository> repository = new AtomicReference<>();
    private final List<BiConsumer<UUID, String>> stored = new CopyOnWriteArrayList<>();

    private final ConcurrentHashMap<UUID, Integer> unwritten = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, Long> learnedAt = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Confirmed> confirmed = new ConcurrentHashMap<>();
    private final AtomicLong heard = new AtomicLong();

    private final AtomicLong lastWarned = new AtomicLong(NEVER);

    private final Scheduler scheduler;
    private final Logger log;
    private final LongSupplier clock;

    public CachingPlayerNameIndex(Scheduler scheduler, Logger log) {
        this(scheduler, log, () -> System.nanoTime() / 1_000_000L);
    }

    public CachingPlayerNameIndex(Scheduler scheduler, Logger log, LongSupplier clock) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    private record Confirmed(List<PlayerRef> holders, long at, long heard) {}

    public void backWith(PlayerNameRepository store, int warmLimit) {
        Objects.requireNonNull(store, "store");
        repository.set(store);
        limit = Math.max(1, warmLimit);
        sharedNames.addAll(store.sharedNames());
        List<PlayerName> recent = store.loadRecent(warmLimit);
        for (int i = recent.size() - 1; i >= 0; i--) {
            remember(recent.get(i));
        }
        warmed = true;
        log.info("event=name_index_warmed rows={}", String.valueOf(recent.size()));
    }

    public Runnable afterStored(BiConsumer<UUID, String> listener) {
        Objects.requireNonNull(listener, "listener");
        stored.add(listener);
        return () -> stored.remove(listener);
    }

    public void rereadSharedNames() {
        PlayerNameRepository store = repository.get();
        if (store != null) {
            sharedNames.addAll(store.sharedNames());
        }
    }

    @Override
    public List<PlayerRef> byName(String name) {
        Objects.requireNonNull(name, "name");
        String key = name.strip().toLowerCase(Locale.ROOT);
        if (key.isEmpty()) {
            return List.of();
        }
        List<PlayerName> found = new ArrayList<>();
        synchronized (lock) {
            for (UUID account : byLowerName.getOrDefault(key, Set.of())) {
                PlayerName row = byAccount.get(account);
                if (row != null) {
                    found.add(row);
                }
            }
        }
        Collections.reverse(found);
        found.sort(Comparator.comparingLong(PlayerName::lastSeen).reversed());
        return found.stream().map(PlayerName::ref).toList();
    }

    @Override
    public List<PlayerRef> storedUnder(String name) {
        Objects.requireNonNull(name, "name");
        PlayerNameRepository store = repository.get();
        String key = key(name.strip());
        if (store == null || key.isEmpty()) {
            return byName(name);
        }
        long now = clock.getAsLong();
        long heardBefore = heard.get();
        Confirmed known = confirmed.get(key);
        if (known != null && known.heard() == heardBefore && now - known.at() < CONFIRMED_FOR_MILLIS) {
            return known.holders();
        }
        List<PlayerName> found;
        try {
            found = confirm(store, name, now);
        } catch (RuntimeException unreachable) {
            storeUnreachable(unreachable);
            return byName(name);
        }
        List<PlayerRef> holders = found.stream().map(PlayerName::ref).toList();
        if (confirmed.size() >= CONFIRMED_NAMES) {
            confirmed.clear();
        }
        confirmed.put(key, new Confirmed(holders, now, heardBefore));
        return holders;
    }

    private List<PlayerName> confirm(PlayerNameRepository store, String name, long now) {
        Map<UUID, PlayerName> fromStore = new LinkedHashMap<>();
        for (PlayerName row : store.underName(name, STORED_HOLDERS)) {
            fromStore.putIfAbsent(row.uuid(), row);
        }
        List<PlayerName> remembered = heldUnder(name);
        List<PlayerName> standing = new ArrayList<>();
        List<PlayerName> unstored = new ArrayList<>();
        for (PlayerName held : remembered) {
            if (stands(held.uuid(), now)) {
                fromStore.remove(held.uuid());
                standing.add(held);
            } else if (!fromStore.containsKey(held.uuid())) {
                Optional<PlayerName> current = store.byUuid(held.uuid());
                if (current.isPresent()) {
                    rememberStored(current.get());
                } else {
                    unstored.add(held);
                }
            }
        }
        standing.sort(Comparator.comparingLong(PlayerName::lastSeen).reversed());
        List<PlayerName> found = new ArrayList<>(standing);
        found.addAll(fromStore.values());
        found.addAll(unstored);
        if (!remembered.isEmpty()
                && !found.isEmpty()
                && !stands(found.getFirst().uuid(), now)) {
            rememberStored(found.getFirst());
        }
        return found;
    }

    private boolean stands(UUID account, long now) {
        if (unwritten.containsKey(account)) {
            return true;
        }
        Long learned = learnedAt.get(account);
        if (learned == null) {
            return false;
        }
        if (now - learned < LEARNED_STANDS_MILLIS) {
            return true;
        }
        learnedAt.remove(account, learned);
        return false;
    }

    private void storeUnreachable(RuntimeException failure) {
        long now = clock.getAsLong();
        long last = lastWarned.get();
        if (last != NEVER && now - last < WARN_EVERY_MILLIS) {
            return;
        }
        if (lastWarned.compareAndSet(last, now)) {
            log.warn(
                    "event=name_store_unreachable reason={}; names are answered from memory until it is back",
                    String.valueOf(failure.getMessage()));
        }
    }

    private List<PlayerName> heldUnder(String name) {
        String key = key(name.strip());
        List<PlayerName> found = new ArrayList<>();
        synchronized (lock) {
            for (UUID account : byLowerName.getOrDefault(key, Set.of())) {
                PlayerName row = byAccount.get(account);
                if (row != null) {
                    found.add(row);
                }
            }
        }
        return found;
    }

    @Override
    public Optional<PlayerRef> byUuid(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid");
        synchronized (lock) {
            return Optional.ofNullable(byAccount.get(uuid)).map(PlayerName::ref);
        }
    }

    @Override
    public Optional<PlayerRef> storedByUuid(UUID uuid) {
        Objects.requireNonNull(uuid, "uuid");
        Optional<PlayerRef> held = byUuid(uuid);
        PlayerNameRepository store = repository.get();
        if (held.isPresent() || store == null) {
            return held;
        }
        Optional<PlayerName> stored;
        try {
            stored = store.byUuid(uuid);
        } catch (RuntimeException unreachable) {
            storeUnreachable(unreachable);
            return held;
        }
        stored.ifPresent(this::rememberIfAbsent);
        return stored.map(PlayerName::ref);
    }

    @Override
    public boolean shared(String name) {
        Objects.requireNonNull(name, "name");
        String key = key(name.strip());
        if (!warmed || sharedNames.contains(key)) {
            return true;
        }
        synchronized (lock) {
            return byLowerName.getOrDefault(key, Set.of()).size() > 1;
        }
    }

    @Override
    public void joining(UUID uuid, String name) {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(name, "name");
        PlayerNameRepository store = repository.get();
        String trimmed = name.strip();
        if (store != null && !trimmed.isEmpty()) {
            noteIfShared(store, uuid, trimmed);
        }
    }

    @Override
    public void record(UUID uuid, String name) {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(name, "name");
        String trimmed = name.strip();
        if (trimmed.isEmpty()) {
            return;
        }
        PlayerName row = new PlayerName(uuid, trimmed, System.currentTimeMillis());
        PlayerNameRepository store = repository.get();
        if (store != null) {
            unwritten.merge(uuid, 1, Integer::sum);
        }
        remember(row);
        nameHeard();
        if (store == null) {
            return;
        }
        scheduler.async(() -> {
            try {
                store.upsert(row);
                noteIfShared(store, uuid, trimmed);
            } catch (RuntimeException unreachable) {
                storeUnreachable(unreachable);
                return;
            } finally {
                unwritten.computeIfPresent(uuid, (account, writes) -> writes > 1 ? writes - 1 : null);
            }
            for (BiConsumer<UUID, String> listener : stored) {
                try {
                    listener.accept(uuid, trimmed);
                } catch (RuntimeException failure) {
                    log.warn(
                            "event=name_stored_listener_failed player={} reason={}",
                            uuid,
                            String.valueOf(failure.getMessage()));
                }
            }
        });
    }

    @Override
    public void learn(UUID uuid, String name) {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(name, "name");
        String trimmed = name.strip();
        if (trimmed.isEmpty()) {
            return;
        }
        long now = clock.getAsLong();
        if (learnedAt.size() > CONFIRMED_NAMES) {
            learnedAt.values().removeIf(at -> now - at >= LEARNED_STANDS_MILLIS);
        }
        learnedAt.put(uuid, now);
        remember(new PlayerName(uuid, trimmed, System.currentTimeMillis()));
        nameHeard();
        PlayerNameRepository store = repository.get();
        if (store != null) {
            scheduler.async(() -> noteIfShared(store, uuid, trimmed));
        }
    }

    private void noteIfShared(PlayerNameRepository store, UUID uuid, String name) {
        for (PlayerName row : store.underName(name, 2)) {
            if (!row.uuid().equals(uuid)) {
                sharedNames.add(key(name));
                return;
            }
        }
    }

    private void remember(PlayerName row) {
        synchronized (lock) {
            PlayerName previous = byAccount.remove(row.uuid());
            if (previous != null) {
                unlink(previous);
            }
            byAccount.put(row.uuid(), row);
            Set<UUID> holders = byLowerName.computeIfAbsent(key(row.name()), name -> new LinkedHashSet<>());
            holders.add(row.uuid());
            if (holders.size() > 1) {
                sharedNames.add(key(row.name()));
            }
            Iterator<PlayerName> oldest = byAccount.values().iterator();
            while (byAccount.size() > limit && oldest.hasNext()) {
                PlayerName gone = oldest.next();
                oldest.remove();
                unlink(gone);
            }
        }
    }

    private void rememberIfAbsent(PlayerName row) {
        synchronized (lock) {
            if (byAccount.containsKey(row.uuid())) {
                return;
            }
            remember(row);
        }
    }

    private void nameHeard() {
        heard.incrementAndGet();
        confirmed.clear();
    }

    private void rememberStored(PlayerName row) {
        synchronized (lock) {
            PlayerName held = byAccount.get(row.uuid());
            if (held != null && held.name().equals(row.name())) {
                return;
            }
            if (stands(row.uuid(), clock.getAsLong())) {
                return;
            }
            remember(row);
        }
    }

    private void unlink(PlayerName row) {
        String key = key(row.name());
        Set<UUID> accounts = byLowerName.get(key);
        if (accounts == null) {
            return;
        }
        accounts.remove(row.uuid());
        if (accounts.isEmpty()) {
            byLowerName.remove(key);
        }
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
