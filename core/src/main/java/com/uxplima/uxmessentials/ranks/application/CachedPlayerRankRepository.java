package com.uxplima.uxmessentials.ranks.application;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;

import com.uxplima.uxmessentials.ranks.application.port.PlayerRankRepository;
import com.uxplima.uxmessentials.ranks.domain.PlayerRank;
import com.uxplima.uxmessentials.ranks.domain.Prestige;
import com.uxplima.uxmessentials.ranks.domain.RankId;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;

public final class CachedPlayerRankRepository implements PlayerRankRepository {

    private static final int SAVE_STRIPES = 64;

    private final PlayerRankRepository delegate;
    private final Scheduler scheduler;
    private final Logger log;
    private final AtomicLong generations = new AtomicLong();
    private final ConcurrentMap<UUID, Long> online = new ConcurrentHashMap<>();
    private final Set<UUID> loading = ConcurrentHashMap.newKeySet();
    private final ConcurrentMap<UUID, Optional<PlayerRank>> pointers = new ConcurrentHashMap<>();
    private final Object[] saveLocks = new Object[SAVE_STRIPES];

    public CachedPlayerRankRepository(PlayerRankRepository delegate, Scheduler scheduler, Logger log) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        for (int stripe = 0; stripe < SAVE_STRIPES; stripe++) {
            saveLocks[stripe] = new Object();
        }
    }

    public void preload(UUID playerId, Duration wait) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(wait, "wait");
        long generation = renew(playerId);
        CompletableFuture<Void> loaded = new CompletableFuture<>();
        boolean marked = loading.add(playerId);
        scheduler.async(() -> {
            try {
                load(playerId, generation);
            } finally {
                if (marked) {
                    loading.remove(playerId);
                }
                loaded.complete(null);
            }
        });
        try {
            loaded.get(wait.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException slow) {
            log.warn("event=rank_preload_slow player={} wait_ms={}", playerId, wait.toMillis());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException unreachable) {
            log.error("rank pointer preload failed for player " + playerId, unreachable);
        }
    }

    public void join(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        online.computeIfAbsent(playerId, id -> generations.incrementAndGet());
        if (!pointers.containsKey(playerId)) {
            loadInBackground(playerId);
        }
    }

    public void quit(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        online.compute(playerId, (id, generation) -> {
            pointers.remove(id);
            return null;
        });
    }

    public void refresh(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        Long generation = online.computeIfPresent(playerId, (id, previous) -> generations.incrementAndGet());
        if (generation != null) {
            scheduler.async(() -> load(playerId, generation));
        }
    }

    public void refreshOnline() {
        for (UUID playerId : List.copyOf(online.keySet())) {
            refresh(playerId);
        }
    }

    public Optional<Optional<PlayerRank>> cached(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        Optional<PlayerRank> hit = pointers.get(playerId);
        if (hit != null) {
            return Optional.of(hit);
        }
        if (online.containsKey(playerId)) {
            loadInBackground(playerId);
        }
        return Optional.empty();
    }

    @Override
    public Optional<PlayerRank> find(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        Optional<PlayerRank> hit = pointers.get(playerId);
        if (hit != null) {
            return hit;
        }
        Long generation = online.get(playerId);
        Optional<PlayerRank> stored = delegate.find(playerId);
        if (generation != null) {
            remember(playerId, generation, stored);
        }
        return stored;
    }

    @Override
    public void save(UUID playerId, RankId rankId, Prestige prestige) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(rankId, "rankId");
        Objects.requireNonNull(prestige, "prestige");
        Optional<PlayerRank> saved = Optional.of(new PlayerRank(rankId, prestige));
        synchronized (saveLocks[Math.floorMod(playerId.hashCode(), SAVE_STRIPES)]) {
            delegate.save(playerId, rankId, prestige);
            online.computeIfPresent(playerId, (id, generation) -> {
                pointers.put(id, saved);
                return generations.incrementAndGet();
            });
        }
    }

    @Override
    public Map<UUID, Integer> prestiged() {
        return delegate.prestiged();
    }

    private long renew(UUID playerId) {
        long generation = generations.incrementAndGet();
        online.compute(playerId, (id, previous) -> {
            pointers.remove(id);
            return generation;
        });
        return generation;
    }

    private void loadInBackground(UUID playerId) {
        Long generation = online.get(playerId);
        if (generation != null && loading.add(playerId)) {
            scheduler.async(() -> {
                try {
                    load(playerId, generation);
                } finally {
                    loading.remove(playerId);
                }
            });
        }
    }

    private void load(UUID playerId, long generation) {
        try {
            remember(playerId, generation, delegate.find(playerId));
        } catch (RuntimeException failure) {
            log.error("failed to load the rank pointer of player " + playerId, failure);
        }
    }

    private void remember(UUID playerId, long generation, Optional<PlayerRank> pointer) {
        online.computeIfPresent(playerId, (id, current) -> {
            if (current == generation) {
                pointers.put(id, pointer);
            }
            return current;
        });
    }
}
