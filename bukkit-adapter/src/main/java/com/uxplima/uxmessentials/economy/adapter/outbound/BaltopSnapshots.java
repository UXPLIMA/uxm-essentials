package com.uxplima.uxmessentials.economy.adapter.outbound;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.economy.application.port.BaltopExemption;
import com.uxplima.uxmessentials.economy.application.port.BaltopRow;
import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BaltopSnapshots {

    @FunctionalInterface
    public interface BannedLookup {
        boolean isBanned(com.uxplima.uxmessentials.shared.domain.PlayerRef owner);
    }

    private final Map<Currency, AtomicReference<List<BaltopRow>>> snapshots = new ConcurrentHashMap<>();
    private final EconomyProvider provider;
    private final BaltopExemption exemption;
    private final Scheduler scheduler;
    private final Duration ttl;
    private final int capacity;
    private final boolean excludeBanned;
    private final java.math.BigDecimal minBalance;
    private final BannedLookup banned;
    private volatile boolean running;

    public BaltopSnapshots(
            EconomyProvider provider,
            BaltopExemption exemption,
            Scheduler scheduler,
            Duration ttl,
            int capacity,
            boolean excludeBanned,
            java.math.BigDecimal minBalance,
            BannedLookup banned) {
        this.provider = Objects.requireNonNull(provider, "provider");
        this.exemption = Objects.requireNonNull(exemption, "exemption");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.ttl = Objects.requireNonNull(ttl, "ttl");
        if (capacity <= 0) {
            throw new IllegalArgumentException("baltop snapshot capacity must be positive: " + capacity);
        }
        this.capacity = capacity;
        this.excludeBanned = excludeBanned;
        this.minBalance = Objects.requireNonNull(minBalance, "minBalance");
        this.banned = Objects.requireNonNull(banned, "banned");
    }

    public void start() {
        if (running) {
            return;
        }
        running = true;
        for (Currency currency : provider.currencies()) {
            if (currency.leaderboardEnabled()) {
                snapshots.computeIfAbsent(currency, c -> new AtomicReference<>(List.of()));
            }
        }
        refreshAll();
        scheduleNext();
    }

    public void stop() {
        running = false;
    }

    public List<BaltopRow> top(Currency currency, int limit) {
        Objects.requireNonNull(currency, "currency");
        if (limit <= 0) {
            throw new IllegalArgumentException("baltop limit must be positive: " + limit);
        }
        if (!currency.leaderboardEnabled()) {
            return List.of();
        }
        AtomicReference<List<BaltopRow>> slot = snapshots.get(currency);
        List<BaltopRow> snapshot = slot == null ? null : slot.get();
        List<BaltopRow> rows = snapshot == null ? buildSnapshot(currency) : snapshot;
        return rows.size() <= limit ? rows : List.copyOf(rows.subList(0, limit));
    }

    public void refreshAll() {
        for (Map.Entry<Currency, AtomicReference<List<BaltopRow>>> entry : snapshots.entrySet()) {
            entry.getValue().set(buildSnapshot(entry.getKey()));
        }
    }

    private List<BaltopRow> buildSnapshot(Currency currency) {
        List<BaltopRow> ranked = provider.top(currency, capacity * 2);
        List<BaltopRow> filtered = new ArrayList<>(Math.min(ranked.size(), capacity));
        for (BaltopRow row : ranked) {
            if (filtered.size() >= capacity) {
                break;
            }
            if (!included(row)) {
                continue;
            }
            filtered.add(row);
        }
        return List.copyOf(filtered);
    }

    private boolean included(BaltopRow row) {
        if (exemption.isExempt(row.owner())) {
            return false;
        }
        if (row.balance().amount().compareTo(minBalance) < 0) {
            return false;
        }
        return !excludeBanned || !banned.isBanned(row.owner());
    }

    private void scheduleNext() {
        scheduler.asyncAfter(ttl, () -> {
            if (!running) {
                return;
            }
            refreshAll();
            scheduleNext();
        });
    }
}
