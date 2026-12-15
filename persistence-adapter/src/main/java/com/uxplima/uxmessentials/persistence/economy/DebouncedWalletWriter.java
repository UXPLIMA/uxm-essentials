package com.uxplima.uxmessentials.persistence.economy;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.economy.application.port.WalletRepository;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DebouncedWalletWriter {

    private final Map<WalletKey, Settle> pending = new ConcurrentHashMap<>();
    private final WalletRepository repo;
    private final Scheduler scheduler;
    private final Logger log;
    private final Duration window;
    private volatile boolean running;

    public DebouncedWalletWriter(WalletRepository repo, Scheduler scheduler, Logger log, Duration window) {
        this.repo = Objects.requireNonNull(repo, "repo");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.window = Objects.requireNonNull(window, "window");
        if (window.isNegative() || window.isZero()) {
            throw new IllegalArgumentException("write-debounce window must be positive: " + window);
        }
    }

    public void start() {
        if (running) {
            return;
        }
        running = true;
        scheduleNext();
    }

    public void enqueue(PlayerRef owner, Money latest) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(latest, "latest");
        WalletKey key = WalletKey.of(owner, latest.currency());
        pending.computeIfAbsent(key, k -> new Settle(owner)).value.set(latest);
    }

    public void flush() {
        for (Map.Entry<WalletKey, Settle> entry : pending.entrySet()) {
            Settle settle = entry.getValue();
            Money latest = settle.value.getAndSet(null);
            if (latest != null) {
                flushOne(entry.getKey(), settle.owner, latest);
            }
        }
    }

    public void stop() {
        running = false;
        flush();
    }

    private void flushOne(WalletKey key, PlayerRef owner, Money latest) {
        try {
            repo.upsertBalance(owner, latest);
        } catch (RuntimeException cause) {
            pending.computeIfAbsent(key, k -> new Settle(owner)).value.compareAndSet(null, latest);
            log.warn("deferred wallet settle for {} failed; will retry next window", owner.uuid());
        }
    }

    private void scheduleNext() {
        scheduler.asyncAfter(window, () -> {
            if (!running) {
                return;
            }
            flush();
            scheduleNext();
        });
    }

    private static final class Settle {
        private final PlayerRef owner;
        private final AtomicReference<Money> value = new AtomicReference<>();

        private Settle(PlayerRef owner) {
            this.owner = owner;
        }
    }
}
