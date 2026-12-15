package com.uxplima.uxmessentials.trade.domain;

public enum TradeState {
    OPEN,
    READY,
    COMMITTED,
    CANCELLED;

    public boolean isTerminal() {
        return this == COMMITTED || this == CANCELLED;
    }
}
