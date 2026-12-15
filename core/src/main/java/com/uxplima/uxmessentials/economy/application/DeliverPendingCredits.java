package com.uxplima.uxmessentials.economy.application;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.application.port.PendingTransactionRepository;
import com.uxplima.uxmessentials.economy.application.port.PendingTransactionRepository.PendingTransaction;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DeliverPendingCredits {

    private final EconomyProvider economy;
    private final PendingTransactionRepository pending;
    private final EconomyNotifier notifier;
    private final PlayerLookup players;
    private final Logger log;
    private final Function<PlayerRef, Set<String>> held;

    public DeliverPendingCredits(
            EconomyProvider economy,
            PendingTransactionRepository pending,
            EconomyNotifier notifier,
            PlayerLookup players,
            Logger log) {
        this(economy, pending, notifier, players, log, player -> Set.of());
    }

    public DeliverPendingCredits(
            EconomyProvider economy,
            PendingTransactionRepository pending,
            EconomyNotifier notifier,
            PlayerLookup players,
            Logger log,
            Function<PlayerRef, Set<String>> held) {
        this.held = Objects.requireNonNull(held, "held");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.pending = Objects.requireNonNull(pending, "pending");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.players = Objects.requireNonNull(players, "players");
        this.log = Objects.requireNonNull(log, "log");
    }

    public void deliver(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        if (!players.isOnline(player.uuid())) {
            return;
        }
        List<PendingTransaction> queued;
        try {
            queued = pending.getAndClearPending(player.uuid(), held.apply(player));
        } catch (RuntimeException failure) {
            log.error("event=pending_credit_read_failed player=" + player.uuid(), failure);
            return;
        }
        Map<String, BigDecimal> totals = new LinkedHashMap<>();
        for (PendingTransaction row : queued) {
            totals.merge(row.currencyId(), row.amount(), BigDecimal::add);
        }
        totals.forEach((currencyId, amount) -> apply(player, currencyId, amount));
    }

    private void apply(PlayerRef player, String currencyId, BigDecimal amount) {
        Optional<Currency> currency = economy.currencies().stream()
                .filter(known -> known.id().value().equalsIgnoreCase(currencyId))
                .findFirst();
        if (currency.isEmpty()) {
            requeue(player, currencyId, amount);
            return;
        }
        Money money = Money.of(currency.get(), amount);
        boolean landed;
        try {
            landed = UncountedMoney.call(() -> economy.credit(player, money)).isOk();
        } catch (RuntimeException failure) {
            log.error("event=pending_credit_failed player=" + player.uuid() + " currency=" + currencyId, failure);
            landed = false;
        }
        if (!landed) {
            requeue(player, currencyId, amount);
            return;
        }
        try {
            notifier.send(
                    player, EconomyMessageKey.PHYSICAL_PENDING_RECEIVED, Map.of("amount", notifier.amount(money)));
        } catch (RuntimeException failure) {
            log.error("event=pending_credit_notice_failed player=" + player.uuid(), failure);
        }
    }

    private void requeue(PlayerRef player, String currencyId, BigDecimal amount) {
        try {
            pending.queueCredit(player, currencyId, amount);
        } catch (RuntimeException failure) {
            log.error(
                    "event=pending_credit_requeue_failed player=" + player.uuid() + " currency=" + currencyId
                            + " amount=" + amount + "; the player is owed that amount",
                    failure);
        }
    }
}
