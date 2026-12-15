package com.uxplima.uxmessentials.shared.application.ledger;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerClaimLedger;
import com.uxplima.uxmessentials.shared.application.port.PlayerClaimLedger.Claims;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.Nullable;

public final class NetworkClaims {

    private static final Duration FIRST_RETRY = Duration.ofSeconds(1);
    private static final Duration LONGEST_RETRY = Duration.ofSeconds(30);

    private final PlayerClaimLedger ledger;
    private final Scheduler scheduler;
    private final Clock clock;
    private final Logger log;
    private final ConcurrentHashMap<UUID, Entry> entries = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, CompletableFuture<Void>> chains = new ConcurrentHashMap<>();
    private final Executor lane = this::onLane;
    private final AtomicLong sessions = new AtomicLong();
    private volatile boolean closing;

    public NetworkClaims(PlayerClaimLedger ledger, Scheduler scheduler, Clock clock, Logger log) {
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.log = Objects.requireNonNull(log, "log");
    }

    public CompletableFuture<Void> load(UUID player) {
        return hold(player, false).loaded;
    }

    public long joined(UUID player) {
        return hold(player, true).session;
    }

    public void drop(UUID player, long session) {
        Objects.requireNonNull(player, "player");
        AtomicReference<@Nullable Entry> gone = new AtomicReference<>();
        entries.computeIfPresent(player, (id, entry) -> {
            if (entry.session != session) {
                return entry;
            }
            gone.set(entry);
            return null;
        });
        Entry removed = gone.get();
        if (removed != null) {
            removed.loaded.completeExceptionally(new CancellationException("the player left"));
        }
    }

    public void dropUnjoined(UUID player) {
        Objects.requireNonNull(player, "player");
        AtomicReference<@Nullable Entry> gone = new AtomicReference<>();
        entries.computeIfPresent(player, (id, entry) -> {
            if (entry.joined) {
                return entry;
            }
            gone.set(entry);
            return null;
        });
        Entry removed = gone.get();
        if (removed != null) {
            removed.loaded.completeExceptionally(new CancellationException("the login was refused"));
        }
    }

    public boolean ready(UUID player) {
        Entry entry = entries.get(Objects.requireNonNull(player, "player"));
        return entry == null || entry.ready;
    }

    public void carryOver(UUID player, LocalClaims local, Runnable carried) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(local, "local");
        Objects.requireNonNull(carried, "carried");
        Entry entry = entries.get(player);
        if (entry == null) {
            return;
        }
        List<Runnable> writes;
        synchronized (entry) {
            if (!entry.ready) {
                entry.pendingCarry = new Carry(local, carried);
                return;
            }
            writes = merge(player, entry, local);
        }
        enqueue(player, () -> applyCarry(writes, carried));
    }

    public boolean hasKit(UUID player, String kit) {
        Objects.requireNonNull(kit, "kit");
        Entry entry = entries.get(Objects.requireNonNull(player, "player"));
        if (entry == null) {
            return false;
        }
        return !entry.ready || entry.kits.contains(kit);
    }

    public CompletableFuture<Boolean> acquireKit(PlayerRef who, String kit) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kit, "kit");
        CompletableFuture<Boolean> answer = new CompletableFuture<>();
        Entry entry = entries.get(who.uuid());
        CompletableFuture<Void> readFirst = entry == null ? CompletableFuture.completedFuture(null) : entry.loaded;
        var unused = readFirst.whenComplete((ignored, failure) -> {
            if (failure != null) {
                answer.completeExceptionally(failure);
                return;
            }
            enqueue(who.uuid(), () -> insert(who, kit, entry, answer));
        });
        return answer;
    }

    public void markKit(UUID player, String kit) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(kit, "kit");
        Entry entry = entries.get(player);
        if (entry != null && !entry.kits.add(kit)) {
            return;
        }
        long now = clock.millis();
        write(player, "record the one-time kit " + kit, () -> ledger.claimKit(player, kit, now));
    }

    public void releaseKit(UUID player, String kit) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(kit, "kit");
        Entry entry = entries.get(player);
        if (entry != null) {
            entry.kits.remove(kit);
        }
        write(player, "reset the one-time kit " + kit, () -> ledger.releaseKit(player, kit));
    }

    public void releaseAllKits(UUID player) {
        Objects.requireNonNull(player, "player");
        Entry entry = entries.get(player);
        if (entry != null) {
            entry.kits.clear();
        }
        write(player, "reset the one-time kits", () -> ledger.releaseAllKits(player));
    }

    public OptionalLong cooldownEnd(UUID player, String scope) {
        Objects.requireNonNull(scope, "scope");
        Entry entry = entries.get(Objects.requireNonNull(player, "player"));
        if (entry == null) {
            return OptionalLong.of(0L);
        }
        if (!entry.ready) {
            return OptionalLong.empty();
        }
        return OptionalLong.of(entry.cooldowns.getOrDefault(scope, 0L));
    }

    public void stampCooldown(UUID player, String scope, long readyAt) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(scope, "scope");
        Entry entry = entries.get(player);
        if (entry != null) {
            entry.cooldowns.put(scope, readyAt);
        }
        write(player, "save the cooldown " + scope, () -> ledger.saveCooldown(player, scope, readyAt));
    }

    public void drain(Duration timeout) {
        Objects.requireNonNull(timeout, "timeout");
        closing = true;
        CompletableFuture<?>[] pending = chains.values().toArray(CompletableFuture[]::new);
        try {
            CompletableFuture.allOf(pending).get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException unfinished) {
            log.warn("event=network_claims_drain_incomplete pending={}", String.valueOf(pending.length));
        }
    }

    private Entry hold(UUID player, boolean joined) {
        Objects.requireNonNull(player, "player");
        AtomicBoolean fresh = new AtomicBoolean();
        Entry entry = entries.compute(player, (id, existing) -> {
            Entry held = existing;
            if (held == null) {
                held = new Entry();
                fresh.set(true);
            }
            if (joined) {
                held.joined = true;
                held.session = sessions.incrementAndGet();
            }
            return held;
        });
        if (fresh.get()) {
            enqueue(player, () -> read(player, entry));
        }
        return entry;
    }

    private void read(UUID player, Entry entry) {
        if (entries.get(player) != entry) {
            return;
        }
        Claims claims;
        try {
            claims = ledger.load(player, clock.millis());
        } catch (RuntimeException failure) {
            retry(player, entry, failure);
            return;
        }
        List<Runnable> writes = List.of();
        @Nullable Carry pending;
        synchronized (entry) {
            entry.kits.addAll(claims.kits());
            entry.cooldowns.putAll(claims.cooldowns());
            pending = entry.pendingCarry;
            entry.pendingCarry = null;
            if (pending != null) {
                writes = merge(player, entry, pending.local());
            }
            entry.ready = true;
        }
        if (pending != null) {
            applyCarry(writes, pending.carried());
        }
        entry.loaded.complete(null);
    }

    private void retry(UUID player, Entry entry, RuntimeException failure) {
        entry.failures++;
        long seconds = Math.min(LONGEST_RETRY.toSeconds(), FIRST_RETRY.toSeconds() << Math.min(entry.failures - 1, 5));
        Duration pause = Duration.ofSeconds(seconds);
        if (entry.failures == 1) {
            log.error(
                    "could not read the kit claims and cooldowns of " + player + "; they stay locked and the read is"
                            + " tried again while they are online",
                    failure);
        } else {
            log.warn(
                    "event=network_claims_read_failed player={} attempt={} retry_in_s={} reason={}",
                    player,
                    String.valueOf(entry.failures),
                    String.valueOf(seconds),
                    failure.toString());
        }
        if (closing) {
            return;
        }
        scheduler.asyncAfter(pause, () -> {
            if (entries.get(player) == entry) {
                enqueue(player, () -> read(player, entry));
            }
        });
    }

    private void insert(PlayerRef who, String kit, @Nullable Entry entry, CompletableFuture<Boolean> answer) {
        long now = clock.millis();
        boolean inserted;
        try {
            inserted = ledger.claimKit(who.uuid(), kit, now);
        } catch (RuntimeException failure) {
            log.error("could not record the one-time kit " + kit + " for " + who.name(), failure);
            scheduler.onEntity(
                    who, () -> answer.completeExceptionally(failure), () -> answer.completeExceptionally(failure));
            return;
        }
        if (entry != null) {
            entry.kits.add(kit);
        }
        scheduler.onEntity(who, () -> answer.complete(inserted), () -> {
            if (inserted) {
                releaseKit(who.uuid(), kit);
            }
            answer.completeExceptionally(new CancellationException("the player left before the kit was granted"));
        });
    }

    private List<Runnable> merge(UUID player, Entry entry, LocalClaims local) {
        long now = clock.millis();
        List<Runnable> writes = new ArrayList<>();
        for (String kit : local.kits()) {
            if (entry.kits.add(kit)) {
                writes.add(() -> ledger.claimKit(player, kit, now));
            }
        }
        for (Map.Entry<String, Long> cooldown : local.cooldowns().entrySet()) {
            String scope = cooldown.getKey();
            long end = cooldown.getValue();
            if (end > now && end > entry.cooldowns.getOrDefault(scope, 0L)) {
                entry.cooldowns.put(scope, end);
                writes.add(() -> ledger.saveCooldown(player, scope, end));
            }
        }
        return writes;
    }

    private void applyCarry(List<Runnable> writes, Runnable carried) {
        try {
            writes.forEach(Runnable::run);
        } catch (RuntimeException failure) {
            log.error(
                    "could not carry kit claims and cooldowns into the database; trying again on the next join",
                    failure);
            return;
        }
        carried.run();
    }

    private void write(UUID player, String what, Runnable io) {
        enqueue(player, () -> {
            try {
                io.run();
            } catch (RuntimeException failure) {
                log.error("could not " + what + " in the database", failure);
            }
        });
    }

    private void enqueue(UUID player, Runnable step) {
        Runnable guarded = () -> {
            try {
                step.run();
            } catch (RuntimeException failure) {
                log.error("a database step for " + player + " failed", failure);
            }
        };
        CompletableFuture<Void> done = new CompletableFuture<>();
        CompletableFuture<Void> previous = chains.put(player, done);
        CompletableFuture<Void> before = previous == null ? CompletableFuture.completedFuture(null) : previous;
        var unused = before.whenCompleteAsync(
                (ignored, failure) -> {
                    try {
                        guarded.run();
                    } finally {
                        chains.remove(player, done);
                        done.complete(null);
                    }
                },
                lane);
    }

    private void onLane(Runnable task) {
        if (closing) {
            task.run();
            return;
        }
        try {
            scheduler.async(task);
        } catch (RuntimeException refused) {
            task.run();
        }
    }

    private record Carry(LocalClaims local, Runnable carried) {}

    private static final class Entry {
        private final CompletableFuture<Void> loaded = new CompletableFuture<>();
        private final Set<String> kits = ConcurrentHashMap.newKeySet();
        private final Map<String, Long> cooldowns = new ConcurrentHashMap<>();
        private volatile boolean ready;
        private volatile boolean joined;
        private long session;
        private @Nullable Carry pendingCarry;
        private int failures;
    }
}
