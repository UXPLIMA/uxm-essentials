package com.uxplima.uxmessentials.economy.domain;

public enum LoanError {
    LIMIT_EXCEEDED(EconomyMessageKey.LOAN_LIMIT_EXCEEDED),

    NOT_FOUND(EconomyMessageKey.LOAN_NOT_FOUND),

    WRONG_DEBTOR(EconomyMessageKey.LOAN_WRONG_DEBTOR),

    INSUFFICIENT_FUNDS(EconomyMessageKey.LOAN_INSUFFICIENT_FUNDS),

    INVALID_TERMS(EconomyMessageKey.LOAN_INVALID_TERMS),

    PROVIDER_UNSUPPORTED(EconomyMessageKey.LOAN_PROVIDER_UNSUPPORTED);

    private final EconomyMessageKey messageKey;

    LoanError(EconomyMessageKey messageKey) {
        this.messageKey = messageKey;
    }

    public EconomyMessageKey messageKey() {
        return messageKey;
    }
}
