package com.uxplima.uxmessentials.trade.application;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.application.port.TradeBus;
import com.uxplima.uxmessentials.trade.application.port.TradeEconomy;
import com.uxplima.uxmessentials.trade.application.port.TradeEscrowStore;
import com.uxplima.uxmessentials.trade.application.port.TradeItemDelivery;
import com.uxplima.uxmessentials.trade.domain.TradeId;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CrossServerTrade {

    static final Duration ABORT_MEMORY = Duration.ofMinutes(10);

    private final TradeEscrowStore escrows;
    private final TradeEconomy economy;
    private final TradeBus bus;
    private final TradeItemDelivery delivery;
    private final Clock clock;
    private final Logger log;
    private final ConcurrentHashMap<TradeId, Instant> aborted = new ConcurrentHashMap<>();

    public CrossServerTrade(
            TradeEscrowStore escrows,
            TradeEconomy economy,
            TradeBus bus,
            TradeItemDelivery delivery,
            Clock clock,
            Logger log) {
        this.escrows = Objects.requireNonNull(escrows, "escrows");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.delivery = Objects.requireNonNull(delivery, "delivery");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.log = Objects.requireNonNull(log, "log");
    }

    public boolean escrow(
            TradeId id,
            PlayerRef owner,
            String counterpartyServer,
            PlayerRef counterparty,
            String itemData,
            int itemCount,
            Map<String, BigDecimal> money) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(counterparty, "counterparty");
        if (!debitAll(owner, money)) {
            return false;
        }
        escrows.escrow(TradeEscrow.held(
                id,
                owner,
                bus.localServer(),
                counterparty,
                counterpartyServer,
                itemData,
                itemCount,
                money,
                clock.instant()));
        if (wasAborted(id)) {
            refund(id, owner.uuid(), false);
            return true;
        }
        bus.send(new TradeSignal(id, TradeSignalType.READY, owner, counterparty, bus.localServer()));
        progress(id, owner.uuid(), counterparty.uuid());
        return true;
    }

    public void onSignal(TradeSignal signal) {
        Objects.requireNonNull(signal, "signal");
        UUID me = signal.to().uuid();
        UUID peer = signal.from().uuid();
        switch (signal.type()) {
            case READY, COMMIT -> progress(signal.tradeId(), me, peer);
            case ABORT -> {
                rememberAbort(signal.tradeId());
                refund(signal.tradeId(), me, false);
            }
            case INVITE, ACCEPT, DECLINE, DELIVERED, NOT_FOUND, BUSY, OPENED -> {}
        }
    }

    public void cancel(TradeId id, UUID owner) {
        refund(id, owner, true);
    }

    public void reconcile(UUID player) {
        Objects.requireNonNull(player, "player");
        for (TradeEscrow row : escrows.findByOwner(player)) {
            UUID peer = row.counterparty().uuid();
            if (row.phase() == TradeEscrowPhase.HELD
                    && escrows.find(row.tradeId(), peer).isEmpty()) {
                refund(row.tradeId(), player, true);
            } else {
                progress(row.tradeId(), player, peer);
            }
        }
    }

    private void progress(TradeId id, UUID me, UUID peer) {
        Optional<TradeEscrow> mine = escrows.find(id, me);
        if (mine.isEmpty()) {
            return;
        }
        if (mine.get().phase() == TradeEscrowPhase.HELD) {
            tryCommit(id, me, peer);
        }
        deliverCounterpart(id, me, peer);
    }

    private void tryCommit(TradeId id, UUID me, UUID peer) {
        Optional<TradeEscrow> peerRow = escrows.find(id, peer);
        if (peerRow.isEmpty() || peerRow.get().phase() != TradeEscrowPhase.HELD) {
            return;
        }
        if (escrows.commitBoth(id, me, peer)) {
            TradeEscrow mine = escrows.find(id, me).orElseThrow();
            bus.send(new TradeSignal(id, TradeSignalType.COMMIT, mine.owner(), mine.counterparty(), bus.localServer()));
        }
    }

    private void deliverCounterpart(TradeId id, UUID me, UUID peer) {
        Optional<TradeEscrow> peerRow = escrows.find(id, peer);
        if (peerRow.isEmpty() || peerRow.get().phase() != TradeEscrowPhase.COMMITTED) {
            maybeCleanup(id, me, peer);
            return;
        }
        TradeEscrow counterpart = peerRow.get();
        PlayerRef recipient = counterpart.counterparty();
        if (counterpart.hasItems() && !delivery.isOnline(recipient)) {
            return;
        }
        if (escrows.claim(id, peer)) {
            depositAll(recipient, counterpart.money());
            delivery.deliver(recipient, counterpart.itemData());
            log.debug("cross-server trade {} delivered to {}", id, recipient.name());
        }
        maybeCleanup(id, me, peer);
    }

    private void refund(TradeId id, UUID owner, boolean announce) {
        Optional<TradeEscrow> mine = escrows.find(id, owner);
        if (mine.isEmpty() || mine.get().phase() != TradeEscrowPhase.HELD) {
            return;
        }
        TradeEscrow row = mine.get();
        if (row.hasItems() && !delivery.isOnline(row.owner())) {
            return;
        }
        if (escrows.beginRefund(id, owner)) {
            depositAll(row.owner(), row.money());
            delivery.deliver(row.owner(), row.itemData());
            if (announce) {
                bus.send(
                        new TradeSignal(id, TradeSignalType.ABORT, row.owner(), row.counterparty(), bus.localServer()));
            }
            log.debug("cross-server trade {} refunded to {}", id, row.owner().name());
        }
    }

    private void rememberAbort(TradeId id) {
        Instant now = clock.instant();
        aborted.values().removeIf(at -> !now.isBefore(at.plus(ABORT_MEMORY)));
        aborted.put(id, now);
    }

    private boolean wasAborted(TradeId id) {
        Instant at = aborted.get(id);
        return at != null && clock.instant().isBefore(at.plus(ABORT_MEMORY));
    }

    private void maybeCleanup(TradeId id, UUID me, UUID peer) {
        boolean mineDone = escrows.find(id, me)
                .map(r -> r.phase() == TradeEscrowPhase.CLAIMED)
                .orElse(true);
        boolean peerDone = escrows.find(id, peer)
                .map(r -> r.phase() == TradeEscrowPhase.CLAIMED)
                .orElse(true);
        if (mineDone && peerDone) {
            escrows.clear(id, me);
            escrows.clear(id, peer);
        }
    }

    private boolean debitAll(PlayerRef owner, Map<String, BigDecimal> money) {
        var taken = new java.util.ArrayList<Map.Entry<String, BigDecimal>>();
        for (Map.Entry<String, BigDecimal> leg : money.entrySet()) {
            if (leg.getValue().signum() <= 0) {
                continue;
            }
            if (economy.withdraw(owner, leg.getValue(), leg.getKey())) {
                taken.add(leg);
            } else {
                taken.forEach(t -> economy.deposit(owner, t.getValue(), t.getKey()));
                return false;
            }
        }
        return true;
    }

    private void depositAll(PlayerRef who, Map<String, BigDecimal> money) {
        for (Map.Entry<String, BigDecimal> leg : money.entrySet()) {
            if (leg.getValue().signum() > 0) {
                economy.deposit(who, leg.getValue(), leg.getKey());
            }
        }
    }
}
