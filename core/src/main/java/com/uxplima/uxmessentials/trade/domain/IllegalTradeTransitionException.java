package com.uxplima.uxmessentials.trade.domain;

public final class IllegalTradeTransitionException extends IllegalStateException {

    public IllegalTradeTransitionException(String message) {
        super(message);
    }
}
