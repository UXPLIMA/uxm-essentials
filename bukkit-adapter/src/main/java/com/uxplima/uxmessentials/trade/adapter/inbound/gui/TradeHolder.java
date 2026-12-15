package com.uxplima.uxmessentials.trade.adapter.inbound.gui;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.domain.TradeId;
import com.uxplima.uxmessentials.trade.domain.TradeSide;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class TradeHolder {

    private final TradeId tradeId;
    private final TradeSide side;
    private final PlayerRef viewer;
    private final PlayerRef counterpart;

    private int selectedCurrency;

    TradeHolder(TradeId tradeId, TradeSide side, PlayerRef viewer, PlayerRef counterpart) {
        this.tradeId = Objects.requireNonNull(tradeId, "tradeId");
        this.side = Objects.requireNonNull(side, "side");
        this.viewer = Objects.requireNonNull(viewer, "viewer");
        this.counterpart = Objects.requireNonNull(counterpart, "counterpart");
    }

    TradeId tradeId() {
        return tradeId;
    }

    TradeSide side() {
        return side;
    }

    PlayerRef viewer() {
        return viewer;
    }

    PlayerRef counterpart() {
        return counterpart;
    }

    int selectedCurrency() {
        return selectedCurrency;
    }

    void cycleCurrency(int count) {
        if (count > 1) {
            selectedCurrency = Math.floorMod(selectedCurrency + 1, count);
        }
    }
}
