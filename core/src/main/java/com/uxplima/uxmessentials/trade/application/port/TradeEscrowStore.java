package com.uxplima.uxmessentials.trade.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.trade.application.TradeEscrow;
import com.uxplima.uxmessentials.trade.domain.TradeId;

public interface TradeEscrowStore {

    void escrow(TradeEscrow escrow);

    Optional<TradeEscrow> find(TradeId tradeId, UUID owner);

    List<TradeEscrow> findByOwner(UUID owner);

    boolean commitBoth(TradeId tradeId, UUID a, UUID b);

    boolean claim(TradeId tradeId, UUID owner);

    boolean beginRefund(TradeId tradeId, UUID owner);

    void clear(TradeId tradeId, UUID owner);
}
