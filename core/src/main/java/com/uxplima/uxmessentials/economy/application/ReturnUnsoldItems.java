package com.uxplima.uxmessentials.economy.application;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;

import com.uxplima.uxmessentials.economy.application.port.ItemReturnStore;
import com.uxplima.uxmessentials.economy.application.port.SellerInventory;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ReturnUnsoldItems {

    @FunctionalInterface
    public interface Sale {

        Map<String, Integer> sell(Map<String, Integer> taken, Paid paid);
    }

    @FunctionalInterface
    public interface Paid {

        void paid(Map<String, Integer> items);
    }

    private record Batch(PlayerRef owner, Map<String, Integer> items) {}

    private final Scheduler scheduler;
    private final SellerInventory inventory;
    private final ItemReturnStore store;
    private final EconomyNotifier notifier;
    private final Logger log;
    private final ConcurrentMap<Long, Batch> inFlight = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong();
    private volatile boolean stopped;

    public ReturnUnsoldItems(
            Scheduler scheduler,
            SellerInventory inventory,
            ItemReturnStore store,
            EconomyNotifier notifier,
            Logger log) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.inventory = Objects.requireNonNull(inventory, "inventory");
        this.store = Objects.requireNonNull(store, "store");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.log = Objects.requireNonNull(log, "log");
    }

    public void sell(PlayerRef seller, Map<String, Integer> taken, Sale sale) {
        Objects.requireNonNull(seller, "seller");
        Objects.requireNonNull(sale, "sale");
        Map<String, Integer> items = Collections.unmodifiableMap(new LinkedHashMap<>(taken));
        long id = track(seller, items);
        if (stopped) {
            keepNow(id);
            return;
        }
        scheduler.async(() -> {
            if (inFlight.remove(id) == null) {
                return;
            }
            Map<String, Integer> paid = new ConcurrentHashMap<>();
            Map<String, Integer> unsold;
            boolean failed = false;
            try {
                Map<String, Integer> sold =
                        sale.sell(items, part -> part.forEach((item, count) -> paid.merge(item, count, Integer::sum)));
                sold.forEach((item, count) -> paid.merge(item, count, Math::max));
                unsold = unsold(items, paid);
            } catch (RuntimeException failure) {
                unsold = unsold(items, paid);
                failed = true;
                log.error(
                        "event=sell_failed seller=" + seller.uuid() + " items=" + items + " paid=" + paid
                                + " (the rest is given back)",
                        failure);
            }
            giveBack(seller, unsold, false);
            if (failed) {
                notifySafely(seller, () -> notifier.send(seller, EconomyMessageKey.SELL_FAILED));
            }
        });
    }

    public void deliverKept(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        Map<String, Integer> kept;
        try {
            kept = store.takeAll(player.uuid());
        } catch (RuntimeException failure) {
            log.error("event=sell_return_read_failed player=" + player.uuid(), failure);
            return;
        }
        giveBack(player, kept, true);
    }

    public void stop() {
        stopped = true;
        for (Long id : inFlight.keySet()) {
            keepNow(id);
        }
    }

    private void giveBack(PlayerRef owner, Map<String, Integer> items, boolean announce) {
        if (items.isEmpty()) {
            return;
        }
        long id = track(owner, items);
        if (stopped) {
            keepNow(id);
            return;
        }
        scheduler.onEntity(
                owner,
                () -> {
                    Batch batch = inFlight.remove(id);
                    if (batch == null) {
                        return;
                    }
                    if (!inventory.giveBack(owner, items)) {
                        inFlight.put(id, batch);
                        keepLater(id);
                        return;
                    }
                    if (announce) {
                        notifySafely(
                                owner,
                                () -> notifier.send(
                                        owner,
                                        EconomyMessageKey.SELL_RETURNED,
                                        Map.of("count", Integer.toString(total(items)))));
                    }
                },
                () -> keepLater(id));
    }

    private long track(PlayerRef owner, Map<String, Integer> items) {
        long id = ids.incrementAndGet();
        inFlight.put(id, new Batch(owner, items));
        return id;
    }

    private void keepLater(long id) {
        if (stopped) {
            keepNow(id);
            return;
        }
        scheduler.async(() -> keepNow(id));
    }

    private void keepNow(long id) {
        Batch batch = inFlight.remove(id);
        if (batch == null || batch.items().isEmpty()) {
            return;
        }
        try {
            store.keep(batch.owner().uuid(), batch.items());
        } catch (RuntimeException failure) {
            log.error("event=sell_return_lost owner=" + batch.owner().uuid() + " items=" + batch.items(), failure);
        }
    }

    private void notifySafely(PlayerRef player, Runnable send) {
        try {
            send.run();
        } catch (RuntimeException failure) {
            log.error("event=sell_notice_failed player=" + player.uuid(), failure);
        }
    }

    private static Map<String, Integer> unsold(Map<String, Integer> taken, Map<String, Integer> sold) {
        Map<String, Integer> rest = new LinkedHashMap<>();
        taken.forEach((id, count) -> {
            int left = count - Math.min(count, Math.max(0, sold.getOrDefault(id, 0)));
            if (left > 0) {
                rest.put(id, left);
            }
        });
        return rest;
    }

    private static int total(Map<String, Integer> items) {
        return items.values().stream().mapToInt(Integer::intValue).sum();
    }
}
