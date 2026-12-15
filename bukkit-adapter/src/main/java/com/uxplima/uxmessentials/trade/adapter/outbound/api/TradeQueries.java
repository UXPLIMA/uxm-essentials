package com.uxplima.uxmessentials.trade.adapter.outbound.api;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.api.query.UxmTradeQuery;
import com.uxplima.uxmessentials.api.view.UxmTrade;
import com.uxplima.uxmessentials.trade.adapter.inbound.gui.TradeSessions;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TradeQueries implements UxmTradeQuery {

    private final TradeSessions sessions;

    public TradeQueries(TradeSessions sessions) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
    }

    @Override
    public boolean isTrading(UUID playerId) {
        return sessions.isTrading(Objects.requireNonNull(playerId, "playerId"));
    }

    @Override
    public Optional<UxmTrade> of(UUID playerId) {
        return sessions.snapshot(Objects.requireNonNull(playerId, "playerId")).map(TradeQueries::view);
    }

    @Override
    public List<UxmTrade> open() {
        return sessions.snapshots().stream().map(TradeQueries::view).toList();
    }

    private static UxmTrade view(TradeSessions.TradeSnapshot snapshot) {
        return new UxmTrade(
                snapshot.id().value(),
                snapshot.initiator().uuid(),
                snapshot.initiator().name(),
                snapshot.partner().uuid(),
                snapshot.partner().name(),
                snapshot.initiatorConfirmed(),
                snapshot.partnerConfirmed());
    }
}
