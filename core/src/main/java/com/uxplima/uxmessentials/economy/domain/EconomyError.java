package com.uxplima.uxmessentials.economy.domain;

public enum EconomyError {
    INSUFFICIENT_FUNDS(EconomyMessageKey.PAY_INSUFFICIENT),

    BALANCE_MAX_EXCEEDED(EconomyMessageKey.BALANCE_MAX_EXCEEDED);

    private final EconomyMessageKey messageKey;

    EconomyError(EconomyMessageKey messageKey) {
        this.messageKey = messageKey;
    }

    public EconomyMessageKey messageKey() {
        return messageKey;
    }
}
