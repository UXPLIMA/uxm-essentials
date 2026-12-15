package com.uxplima.uxmessentials.trade.application;

import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.application.port.TradeItemReceiver;
import com.uxplima.uxmessentials.trade.application.port.TradeItemReturns;
import com.uxplima.uxmessentials.trade.domain.TradeMessageKey;
import com.uxplima.uxmessentials.vaults.domain.VaultContents;

public final class ReturnTradeItems {

    static final int FINISH_ATTEMPTS = 4;

    private static final Duration FIRST_RETRY = Duration.ofSeconds(2);

    private final Scheduler scheduler;
    private final TradeItemReturns returns;
    private final TradeItemReceiver receiver;
    private final Notifier notifier;
    private final Logger log;
    private final BooleanSupplier running;

    public ReturnTradeItems(
            Scheduler scheduler,
            TradeItemReturns returns,
            TradeItemReceiver receiver,
            Notifier notifier,
            Logger log,
            BooleanSupplier running) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.returns = Objects.requireNonNull(returns, "returns");
        this.receiver = Objects.requireNonNull(receiver, "receiver");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.log = Objects.requireNonNull(log, "log");
        this.running = Objects.requireNonNull(running, "running");
    }

    public boolean running() {
        return running.getAsBoolean();
    }

    public void keep(PlayerRef owner, VaultContents items) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(items, "items");
        if (items.isEmpty()) {
            return;
        }
        offTick(() -> keepNow(owner, items));
    }

    public void deliverKept(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        List<TradeItemReturns.Kept> kept;
        try {
            kept = returns.claimable(owner.uuid());
        } catch (RuntimeException failure) {
            log.error("event=trade_return_read_failed player=" + owner.uuid(), failure);
            return;
        }
        for (TradeItemReturns.Kept batch : kept) {
            String claimant = UUID.randomUUID().toString();
            boolean claimed;
            try {
                claimed = returns.claim(batch.id(), claimant);
            } catch (RuntimeException failure) {
                log.error("event=trade_return_claim_failed player=" + owner.uuid() + " id=" + batch.id(), failure);
                continue;
            }
            if (claimed) {
                scheduler.onEntity(
                        owner,
                        () -> give(owner, batch, claimant),
                        () -> offTick(() -> release(owner, batch, claimant)));
            }
        }
    }

    private void give(PlayerRef owner, TradeItemReturns.Kept batch, String claimant) {
        Optional<TradeItemReceiver.Receipt> receipt;
        try {
            receipt = receiver.give(owner, batch.items());
        } catch (RuntimeException failure) {
            log.error("event=trade_return_give_failed player=" + owner.uuid() + " (kept for the next join)", failure);
            offTick(() -> release(owner, batch, claimant));
            return;
        }
        if (receipt.isEmpty()) {
            offTick(() -> release(owner, batch, claimant));
            return;
        }
        TradeItemReceiver.Receipt given = receipt.get();
        offTick(() -> finish(owner, batch, claimant, given.leftover(), 1));
        if (given.given() > 0) {
            notifier.send(
                    owner, TradeMessageKey.TRADE_RETURNS_DELIVERED, Map.of("count", Integer.toString(given.given())));
        }
        if (!given.leftover().isEmpty()) {
            notifier.send(
                    owner,
                    TradeMessageKey.TRADE_RETURNS_KEPT,
                    Map.of("count", Integer.toString(given.leftoverCount())));
        }
    }

    private void finish(
            PlayerRef owner, TradeItemReturns.Kept batch, String claimant, VaultContents rest, int attempt) {
        try {
            if (!returns.finish(batch.id(), claimant, rest)) {
                log.warn("event=trade_return_claim_lost player={} id={}", owner.uuid(), batch.id());
            }
        } catch (RuntimeException failure) {
            if (attempt < FINISH_ATTEMPTS && running.getAsBoolean()) {
                Duration delay = FIRST_RETRY.multipliedBy(1L << (attempt - 1));
                scheduler.asyncAfter(delay, () -> finish(owner, batch, claimant, rest, attempt + 1));
                return;
            }
            log.error(
                    "event=trade_return_finish_failed player=" + owner.uuid() + " id=" + batch.id()
                            + "; the batch is handed over again once its claim goes stale, a duplicate",
                    failure);
        }
    }

    private void release(PlayerRef owner, TradeItemReturns.Kept batch, String claimant) {
        try {
            returns.release(batch.id(), claimant);
        } catch (RuntimeException failure) {
            log.error("event=trade_return_release_failed player=" + owner.uuid() + " id=" + batch.id(), failure);
        }
    }

    private void offTick(Runnable storageWork) {
        if (!running.getAsBoolean()) {
            storageWork.run();
            return;
        }
        scheduler.async(storageWork);
    }

    private void keepNow(PlayerRef owner, VaultContents items) {
        try {
            returns.keep(owner.uuid(), items);
        } catch (RuntimeException failure) {
            log.error(
                    "event=trade_return_keep_failed player=" + owner.uuid() + " items="
                            + items.payload()
                                    .map(Base64.getEncoder()::encodeToString)
                                    .orElse(""),
                    failure);
        }
    }
}
