package com.uxplima.uxmessentials.economy.domain;

public enum AmountParseError {
    NOT_A_NUMBER(EconomyMessageKey.PAY_INVALID_AMOUNT),

    NOT_POSITIVE(EconomyMessageKey.PAY_INVALID_AMOUNT);

    private final EconomyMessageKey messageKey;

    AmountParseError(EconomyMessageKey messageKey) {
        this.messageKey = messageKey;
    }

    public EconomyMessageKey messageKey() {
        return messageKey;
    }
}
