package com.uxplima.uxmessentials.trade.domain;

public enum TradeSide {
    INITIATOR,
    PARTNER;

    public TradeSide other() {
        return this == INITIATOR ? PARTNER : INITIATOR;
    }
}
