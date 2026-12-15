package com.uxplima.uxmessentials.trade.adapter.inbound.gui;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.domain.TradeId;
import com.uxplima.uxmessentials.trade.domain.TradeSide;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class TradeSessions {

    private final ConcurrentHashMap<TradeId, TradeExchange> byTrade = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, TradeExchange> byPlayer = new ConcurrentHashMap<>();

    void register(TradeExchange exchange) {
        Objects.requireNonNull(exchange, "exchange");
        byTrade.put(exchange.id(), exchange);
        byPlayer.put(exchange.participant(TradeSide.INITIATOR).uuid(), exchange);
        byPlayer.put(exchange.participant(TradeSide.PARTNER).uuid(), exchange);
    }

    @Nullable TradeExchange find(UUID player) {
        Objects.requireNonNull(player, "player");
        return byPlayer.get(player);
    }

    @Nullable TradeExchange find(TradeId tradeId) {
        Objects.requireNonNull(tradeId, "tradeId");
        return byTrade.get(tradeId);
    }

    public boolean isTrading(UUID player) {
        Objects.requireNonNull(player, "player");
        return byPlayer.containsKey(player);
    }

    void remove(TradeExchange exchange) {
        Objects.requireNonNull(exchange, "exchange");
        byTrade.remove(exchange.id());
        byPlayer.remove(exchange.participant(TradeSide.INITIATOR).uuid());
        byPlayer.remove(exchange.participant(TradeSide.PARTNER).uuid());
    }

    public Optional<TradeSnapshot> snapshot(UUID player) {
        Objects.requireNonNull(player, "player");
        return Optional.ofNullable(byPlayer.get(player)).map(TradeSessions::snapshotOf);
    }

    public List<TradeSnapshot> snapshots() {
        return byTrade.values().stream().map(TradeSessions::snapshotOf).toList();
    }

    private static TradeSnapshot snapshotOf(TradeExchange exchange) {
        return new TradeSnapshot(
                exchange.id(),
                exchange.participant(TradeSide.INITIATOR),
                exchange.participant(TradeSide.PARTNER),
                exchange.confirmed(TradeSide.INITIATOR),
                exchange.confirmed(TradeSide.PARTNER));
    }

    public record TradeSnapshot(
            TradeId id, PlayerRef initiator, PlayerRef partner, boolean initiatorConfirmed, boolean partnerConfirmed) {

        public TradeSnapshot {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(initiator, "initiator");
            Objects.requireNonNull(partner, "partner");
        }
    }

    Collection<TradeExchange> all() {
        return List.copyOf(byTrade.values());
    }

    public int openCount() {
        return byTrade.size();
    }
}
