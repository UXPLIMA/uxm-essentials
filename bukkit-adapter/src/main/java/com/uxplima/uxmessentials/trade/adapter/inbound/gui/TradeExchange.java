package com.uxplima.uxmessentials.trade.adapter.inbound.gui;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.domain.TradeId;
import com.uxplima.uxmessentials.trade.domain.TradeOffer;
import com.uxplima.uxmessentials.trade.domain.TradeSession;
import com.uxplima.uxmessentials.trade.domain.TradeSide;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class TradeExchange {

    enum Outcome {
        CHANGED,
        COMMITTED,
        IGNORED
    }

    private final TradeHolder initiatorHolder;
    private final TradeHolder partnerHolder;
    private final AtomicBoolean settled = new AtomicBoolean(false);
    private final CommitGate commitGate = new CommitGate(TradeSide.values().length);

    private TradeSession session;
    private @Nullable ItemStack @Nullable [] initiatorOffer;
    private @Nullable ItemStack @Nullable [] partnerOffer;
    private final Map<String, BigDecimal> initiatorMoney = new HashMap<>();
    private final Map<String, BigDecimal> partnerMoney = new HashMap<>();
    private long initiatorExperience;
    private long partnerExperience;

    TradeExchange(TradeSession session, TradeHolder initiatorHolder, TradeHolder partnerHolder) {
        this.session = Objects.requireNonNull(session, "session");
        this.initiatorHolder = Objects.requireNonNull(initiatorHolder, "initiatorHolder");
        this.partnerHolder = Objects.requireNonNull(partnerHolder, "partnerHolder");
    }

    TradeId id() {
        return initiatorHolder.tradeId();
    }

    TradeHolder holder(TradeSide side) {
        return side == TradeSide.INITIATOR ? initiatorHolder : partnerHolder;
    }

    PlayerRef participant(TradeSide side) {
        return holder(side).viewer();
    }

    synchronized void applyOffer(TradeSide side, @Nullable ItemStack[] offer) {
        if (session.state().isTerminal()) {
            return;
        }
        if (side == TradeSide.INITIATOR) {
            initiatorOffer = offer;
        } else {
            partnerOffer = offer;
        }
        restake(side);
    }

    synchronized void setMoney(TradeSide side, String currencyId, BigDecimal amount) {
        Objects.requireNonNull(currencyId, "currencyId");
        Objects.requireNonNull(amount, "amount");
        if (session.state().isTerminal()) {
            return;
        }
        Map<String, BigDecimal> money = side == TradeSide.INITIATOR ? initiatorMoney : partnerMoney;
        if (amount.signum() <= 0) {
            money.remove(currencyId);
        } else {
            money.put(currencyId, amount);
        }
        restake(side);
    }

    synchronized Map<String, BigDecimal> money(TradeSide side) {
        return Map.copyOf(side == TradeSide.INITIATOR ? initiatorMoney : partnerMoney);
    }

    synchronized void setExperience(TradeSide side, long points) {
        if (session.state().isTerminal()) {
            return;
        }
        long clamped = Math.max(points, 0L);
        if (side == TradeSide.INITIATOR) {
            initiatorExperience = clamped;
        } else {
            partnerExperience = clamped;
        }
        restake(side);
    }

    synchronized long experience(TradeSide side) {
        return side == TradeSide.INITIATOR ? initiatorExperience : partnerExperience;
    }

    synchronized void captureItems(TradeSide side, @Nullable ItemStack[] offer) {
        if (side == TradeSide.INITIATOR) {
            initiatorOffer = offer;
        } else {
            partnerOffer = offer;
        }
    }

    private void restake(TradeSide side) {
        @Nullable ItemStack[] items = side == TradeSide.INITIATOR ? initiatorOffer : partnerOffer;
        Map<String, BigDecimal> money = side == TradeSide.INITIATOR ? initiatorMoney : partnerMoney;
        long experience = side == TradeSide.INITIATOR ? initiatorExperience : partnerExperience;
        session = session.withOffer(side, new TradeOffer(TradeItemCodec.items(items), Map.copyOf(money), experience));
    }

    synchronized Outcome confirm(TradeSide side) {
        if (session.state().isTerminal()) {
            return Outcome.IGNORED;
        }
        session = session.confirm(side);
        if (!session.bothConfirmed()) {
            return Outcome.CHANGED;
        }
        if (!settled.compareAndSet(false, true)) {
            return Outcome.IGNORED;
        }
        session = session.ready().commit();
        commitGate.arm();
        return Outcome.COMMITTED;
    }

    synchronized boolean freezeSide(TradeSide side, @Nullable ItemStack[] offer) {
        if (!commitGate.claimSide(side)) {
            return false;
        }
        captureItems(side, offer);
        return true;
    }

    CommitGate commitGate() {
        return commitGate;
    }

    boolean beginCancel() {
        return settled.compareAndSet(false, true);
    }

    synchronized void markCancelled() {
        if (!session.state().isTerminal()) {
            session = session.cancel();
        }
    }

    synchronized TradeSession session() {
        return session;
    }

    synchronized boolean confirmed(TradeSide side) {
        return session.confirmed(side);
    }

    synchronized @Nullable ItemStack @Nullable [] offer(TradeSide side) {
        return side == TradeSide.INITIATOR ? initiatorOffer : partnerOffer;
    }
}
