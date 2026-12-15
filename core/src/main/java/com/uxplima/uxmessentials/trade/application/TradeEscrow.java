package com.uxplima.uxmessentials.trade.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.domain.TradeId;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record TradeEscrow(
        TradeId tradeId,
        PlayerRef owner,
        String ownerServer,
        PlayerRef counterparty,
        String counterpartyServer,
        String itemData,
        int itemCount,
        Map<String, BigDecimal> money,
        TradeEscrowPhase phase,
        Instant createdAt) {

    public TradeEscrow {
        Objects.requireNonNull(tradeId, "tradeId");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(ownerServer, "ownerServer");
        Objects.requireNonNull(counterparty, "counterparty");
        Objects.requireNonNull(counterpartyServer, "counterpartyServer");
        Objects.requireNonNull(itemData, "itemData");
        Objects.requireNonNull(money, "money");
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(createdAt, "createdAt");
        money = Map.copyOf(money);
        if (itemCount < 0) {
            throw new IllegalArgumentException("itemCount must not be negative: " + itemCount);
        }
    }

    public static TradeEscrow held(
            TradeId tradeId,
            PlayerRef owner,
            String ownerServer,
            PlayerRef counterparty,
            String counterpartyServer,
            String itemData,
            int itemCount,
            Map<String, BigDecimal> money,
            Instant createdAt) {
        return new TradeEscrow(
                tradeId,
                owner,
                ownerServer,
                counterparty,
                counterpartyServer,
                itemData,
                itemCount,
                money,
                TradeEscrowPhase.HELD,
                createdAt);
    }

    public TradeEscrow withPhase(TradeEscrowPhase next) {
        Objects.requireNonNull(next, "next");
        return new TradeEscrow(
                tradeId,
                owner,
                ownerServer,
                counterparty,
                counterpartyServer,
                itemData,
                itemCount,
                money,
                next,
                createdAt);
    }

    public boolean hasItems() {
        return !itemData.isBlank();
    }
}
