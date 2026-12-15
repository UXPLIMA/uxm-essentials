package com.uxplima.uxmessentials.persistence.trade;

import java.time.Clock;
import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.trade.application.port.TradeEscrowStore;
import com.uxplima.uxmessentials.trade.application.port.TradeItemReturns;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TradeRepositories {

    private TradeRepositories() {}

    public static TradeEscrowStore escrowStore(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqTradeEscrowStore(persistence.dsl());
    }

    public static TradeItemReturns itemReturns(Persistence persistence, Clock clock, Logger log) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqTradeItemReturns(persistence.dsl(), clock, log);
    }
}
