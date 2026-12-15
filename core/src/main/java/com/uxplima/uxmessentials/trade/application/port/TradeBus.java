package com.uxplima.uxmessentials.trade.application.port;

import java.util.function.Consumer;

import com.uxplima.uxmessentials.trade.application.TradeSignal;

public interface TradeBus {

    void send(TradeSignal signal);

    void subscribe(Consumer<TradeSignal> handler);

    String localServer();

    boolean healthy();
}
