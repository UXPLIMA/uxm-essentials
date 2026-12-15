package com.uxplima.uxmessentials.trade.adapter.inbound.gui;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.domain.TradeId;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class CrossTradeHolder {

    private final TradeId tradeId;
    private final PlayerRef local;
    private final PlayerRef remote;
    private final String remoteServer;
    private final AtomicBoolean escrowed = new AtomicBoolean(false);

    CrossTradeHolder(TradeId tradeId, PlayerRef local, PlayerRef remote, String remoteServer) {
        this.tradeId = Objects.requireNonNull(tradeId, "tradeId");
        this.local = Objects.requireNonNull(local, "local");
        this.remote = Objects.requireNonNull(remote, "remote");
        this.remoteServer = Objects.requireNonNull(remoteServer, "remoteServer");
    }

    TradeId tradeId() {
        return tradeId;
    }

    PlayerRef local() {
        return local;
    }

    PlayerRef remote() {
        return remote;
    }

    String remoteServer() {
        return remoteServer;
    }

    boolean beginEscrow() {
        return escrowed.compareAndSet(false, true);
    }

    boolean escrowed() {
        return escrowed.get();
    }
}
