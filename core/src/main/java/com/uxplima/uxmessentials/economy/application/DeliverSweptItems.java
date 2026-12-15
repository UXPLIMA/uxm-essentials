package com.uxplima.uxmessentials.economy.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Function;

import com.uxplima.uxmessentials.economy.application.port.ItemDeliveryQueue;
import com.uxplima.uxmessentials.economy.application.port.ItemDeliveryQueue.ItemDelivery;
import com.uxplima.uxmessentials.economy.application.port.ItemPurse;
import com.uxplima.uxmessentials.economy.application.port.TransactionHistory;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyId;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.EconomyReason;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.Transaction;
import com.uxplima.uxmessentials.economy.domain.event.WalletCredited;
import com.uxplima.uxmessentials.economy.domain.event.WalletDebited;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.DomainEvent;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DeliverSweptItems {

    static final Duration RETRY_AFTER = Duration.ofMinutes(1);

    private static final int LOCK_STRIPES = 64;

    private final ItemDeliveryQueue queue;
    private final Function<Currency, Optional<ItemPurse>> purses;
    private final CurrencyRegistry currencies;
    private final TransactionHistory history;
    private final EconomyNotifier notifier;
    private final DomainEventPublisher events;
    private final Consumer<PlayerRef> resetApplied;
    private final PlayerLookup players;
    private final Scheduler scheduler;
    private final Logger log;
    private final Clock clock;
    private final String claimant = UUID.randomUUID().toString();
    private final Map<String, BigDecimal> unfinished = new ConcurrentHashMap<>();
    private final Set<String> stuckResets = ConcurrentHashMap.newKeySet();

    private final AtomicBoolean retryPlanned = new AtomicBoolean();
    private final Object[] playerLocks = new Object[LOCK_STRIPES];

    public DeliverSweptItems(
            ItemDeliveryQueue queue,
            Function<Currency, Optional<ItemPurse>> purses,
            CurrencyRegistry currencies,
            TransactionHistory history,
            EconomyNotifier notifier,
            DomainEventPublisher events,
            Consumer<PlayerRef> resetApplied,
            PlayerLookup players,
            Scheduler scheduler,
            Logger log,
            Clock clock) {
        this.queue = Objects.requireNonNull(queue, "queue");
        this.purses = Objects.requireNonNull(purses, "purses");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.history = Objects.requireNonNull(history, "history");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.resetApplied = Objects.requireNonNull(resetApplied, "resetApplied");
        this.players = Objects.requireNonNull(players, "players");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.clock = Objects.requireNonNull(clock, "clock");
        for (int i = 0; i < LOCK_STRIPES; i++) {
            playerLocks[i] = new Object();
        }
    }

    public record OnlineGive(int players, int heldBack) {}

    public void onJoin(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        retryUnfinished();
        deliver(player, true);
    }

    public void toOnline(List<PlayerRef> online) {
        Objects.requireNonNull(online, "online");
        handOut(online);
    }

    public OnlineGive giveNow(List<PlayerRef> online, Money amount, EconomyReason reason) {
        Objects.requireNonNull(online, "online");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(reason, "reason");
        if (online.isEmpty()) {
            return new OnlineGive(0, 0);
        }
        List<UUID> owners = new ArrayList<>(online.size());
        for (PlayerRef player : online) {
            owners.add(player.uuid());
        }
        queue.queueGive(
                UUID.randomUUID().toString(), owners, amount.currency().id().value(), amount.amount(), reason);
        return new OnlineGive(owners.size(), handOut(online));
    }

    public Set<String> heldCurrencies(PlayerRef player) {
        return queue.resetsWaiting(player.uuid());
    }

    public void retryUnfinished() {
        for (Map.Entry<String, BigDecimal> entry : List.copyOf(unfinished.entrySet())) {
            String id = entry.getKey();
            try {
                queue.touch(id, claimant);
                if (!queue.finish(id, claimant, entry.getValue())) {
                    log.warn("event=swept_items_finish_moot id={}", id);
                }
                unfinished.remove(id);
            } catch (RuntimeException failure) {
                log.warn("event=swept_items_finish_retry_failed id={} reason={}", id, failure.toString());
            }
        }
        if (!unfinished.isEmpty()) {
            planRetry();
        }
    }

    private int handOut(List<PlayerRef> online) {
        retryUnfinished();
        if (online.isEmpty()) {
            return 0;
        }
        List<UUID> ids = new ArrayList<>(online.size());
        for (PlayerRef player : online) {
            ids.add(player.uuid());
        }
        List<UUID> waiting;
        try {
            waiting = queue.waiting(ids);
        } catch (RuntimeException failure) {
            log.error("event=swept_items_read_failed players=" + ids.size(), failure);
            return online.size();
        }
        int left = 0;
        for (PlayerRef player : online) {
            if (waiting.contains(player.uuid()) && !deliver(player, false)) {
                left++;
            }
        }
        return left;
    }

    private void planRetry() {
        if (!retryPlanned.compareAndSet(false, true)) {
            return;
        }
        try {
            scheduler.asyncAfter(RETRY_AFTER, () -> {
                retryPlanned.set(false);
                retryUnfinished();
            });
        } catch (RuntimeException refused) {
            retryPlanned.set(false);
            log.warn("event=swept_items_retry_unplanned reason={}", refused.toString());
        }
    }

    private boolean deliver(PlayerRef player, boolean withHeldBack) {
        synchronized (playerLocks[Math.floorMod(player.uuid().hashCode(), LOCK_STRIPES)]) {
            return deliverHeld(player, withHeldBack);
        }
    }

    private boolean deliverHeld(PlayerRef player, boolean withHeldBack) {
        if (!players.isOnline(player.uuid())) {
            return false;
        }
        List<ItemDelivery> open;
        try {
            open = queue.claimable(player.uuid(), withHeldBack);
        } catch (RuntimeException failure) {
            log.error("event=swept_items_read_failed player=" + player.uuid(), failure);
            return false;
        }
        Map<String, List<ItemDelivery>> byCurrency = new LinkedHashMap<>();
        for (ItemDelivery delivery : open) {
            if (unfinished.containsKey(delivery.id())) {
                continue;
            }
            byCurrency
                    .computeIfAbsent(delivery.currency(), id -> new ArrayList<>())
                    .add(delivery);
        }
        boolean allLanded = true;
        for (Map.Entry<String, List<ItemDelivery>> currency : byCurrency.entrySet()) {
            allLanded &= deliverCurrency(player, currency.getKey(), currency.getValue());
        }
        return allLanded;
    }

    private boolean deliverCurrency(PlayerRef player, String currencyId, List<ItemDelivery> deliveries) {
        Optional<Currency> currency = currencies.find(CurrencyId.of(currencyId));
        Optional<ItemPurse> purse = currency.flatMap(purses);
        if (currency.isEmpty() || purse.isEmpty()) {
            return false;
        }
        List<ItemDelivery> ordered = new ArrayList<>(deliveries.size());
        for (ItemDelivery delivery : deliveries) {
            if (delivery.kind() == ItemDeliveryQueue.Kind.RESET) {
                ordered.add(delivery);
            }
        }
        for (ItemDelivery delivery : deliveries) {
            if (delivery.kind() == ItemDeliveryQueue.Kind.GIVE) {
                ordered.add(delivery);
            }
        }
        boolean allLanded = true;
        boolean resetLanded = false;
        for (ItemDelivery seen : ordered) {
            Optional<ItemDelivery> claimed = queue.claim(seen.id(), claimant);
            if (claimed.isEmpty()) {
                if (seen.kind() == ItemDeliveryQueue.Kind.RESET) {
                    return false;
                }
                continue;
            }
            ItemDelivery delivery = claimed.get();
            Optional<BigDecimal> rest = handOver(player, currency.get(), purse.get(), delivery);
            if (rest.isEmpty()) {
                queue.release(delivery.id(), claimant);
                if (delivery.kind() == ItemDeliveryQueue.Kind.RESET) {
                    stuck(player, currencyId);
                }
                return false;
            }
            allLanded &= rest.get().signum() == 0;
            if (delivery.kind() == ItemDeliveryQueue.Kind.RESET) {
                stuckResets.remove(player.uuid() + ":" + currencyId);
                resetLanded = true;
            }
        }
        if (resetLanded) {
            payWaitingCredits(player);
        }
        return allLanded;
    }

    private void stuck(PlayerRef player, String currencyId) {
        if (stuckResets.add(player.uuid() + ":" + currencyId)) {
            log.error(
                    "event=swept_items_reset_stuck player=" + player.uuid() + " currency=" + currencyId
                            + " (the reset could not be applied; that currency's gives and offline credits wait"
                            + " for it, and it is tried again on every pass and join)",
                    new IllegalStateException("reset of " + currencyId + " not applied"));
        }
    }

    private void payWaitingCredits(PlayerRef player) {
        try {
            resetApplied.accept(player);
        } catch (RuntimeException failure) {
            log.error("event=swept_items_credits_after_reset_failed player=" + player.uuid(), failure);
        }
    }

    private Optional<BigDecimal> handOver(PlayerRef player, Currency currency, ItemPurse purse, ItemDelivery delivery) {
        Money amount = Money.of(currency, delivery.amount());
        try {
            return switch (delivery.kind()) {
                case GIVE -> give(player, purse, amount, delivery);
                case RESET -> reset(player, purse, amount, delivery);
            };
        } catch (RuntimeException failure) {
            log.error("event=swept_items_failed player=" + player.uuid() + " id=" + delivery.id(), failure);
            return Optional.empty();
        }
    }

    private Optional<BigDecimal> give(PlayerRef player, ItemPurse purse, Money amount, ItemDelivery delivery) {
        Optional<ItemPurse.Change> change = purse.give(player, amount);
        if (change.isEmpty()) {
            return Optional.empty();
        }
        BigDecimal delivered =
                change.get().after().subtract(change.get().before()).max(BigDecimal.ZERO);
        BigDecimal rest = amount.amount().subtract(delivered).max(BigDecimal.ZERO);
        finish(delivery, rest);
        Currency currency = amount.currency();
        if (delivered.signum() > 0) {
            Money moved = Money.of(currency, delivered);
            recorded(player, moved, Money.of(currency, change.get().after()), true, delivery.reason());
            notifier.send(player, EconomyMessageKey.ECO_ITEMS_DELIVERED, Map.of("amount", notifier.amount(moved)));
        }
        if (rest.signum() > 0) {
            notifier.send(
                    player,
                    EconomyMessageKey.ECO_ITEMS_WAITING,
                    Map.of("amount", notifier.amount(Money.of(currency, rest))));
        }
        return Optional.of(rest);
    }

    private Optional<BigDecimal> reset(PlayerRef player, ItemPurse purse, Money target, ItemDelivery delivery) {
        Optional<ItemPurse.Change> change = purse.setTo(player, target);
        if (change.isEmpty()) {
            return Optional.empty();
        }
        BigDecimal before = change.get().before();
        BigDecimal after = change.get().after();
        BigDecimal shortfall = target.amount().subtract(after).max(BigDecimal.ZERO);
        finish(delivery, shortfall);
        Currency currency = target.currency();
        int sign = after.compareTo(before);
        if (sign != 0) {
            Money delta = Money.of(currency, after.subtract(before).abs());
            recorded(player, delta, Money.of(currency, after), sign > 0, delivery.reason());
        }
        notifier.send(player, EconomyMessageKey.ECO_ITEMS_RESET, Map.of("amount", notifier.amount(target)));
        if (shortfall.signum() > 0) {
            notifier.send(
                    player,
                    EconomyMessageKey.ECO_ITEMS_WAITING,
                    Map.of("amount", notifier.amount(Money.of(currency, shortfall))));
        }
        return Optional.of(shortfall);
    }

    private void recorded(PlayerRef player, Money moved, Money resulting, boolean credit, EconomyReason reason) {
        Instant now = clock.instant();
        String ownerId = player.uuid().toString();
        DomainEvent event;
        if (credit) {
            history.recordCredit(ownerId, moved, reason, now.toEpochMilli());
            event = new WalletCredited(
                    player, moved, resulting, Transaction.credit(player, moved, resulting, now), now, false);
        } else {
            history.recordDebit(ownerId, moved, reason, now.toEpochMilli());
            event = new WalletDebited(
                    player, moved, resulting, Transaction.debit(player, moved, resulting, now), now, false);
        }
        try {
            events.publish(event);
        } catch (RuntimeException failure) {
            log.error("event=swept_items_event_failed player=" + player.uuid(), failure);
        }
    }

    private void finish(ItemDelivery delivery, BigDecimal rest) {
        boolean finished;
        try {
            finished = queue.finish(delivery.id(), claimant, rest);
        } catch (RuntimeException failure) {
            unfinished.put(delivery.id(), rest);
            planRetry();
            log.error(
                    "event=swept_items_finish_failed id=" + delivery.id() + " owner=" + delivery.owner()
                            + " (handed over; the finish is tried again)",
                    failure);
            return;
        }
        if (!finished) {
            log.warn("event=swept_items_claim_lost id={} owner={}", delivery.id(), delivery.owner());
        }
    }
}
