package com.uxplima.uxmessentials.economy.domain;

public enum BankError {
    ID_TAKEN(EconomyMessageKey.BANK_ID_TAKEN),

    NAME_INVALID(EconomyMessageKey.BANK_NAME_INVALID),

    NOT_FOUND(EconomyMessageKey.BANK_NOT_FOUND),

    NO_PERMISSION(EconomyMessageKey.BANK_NO_PERMISSION),

    INSUFFICIENT_FUNDS(EconomyMessageKey.BANK_INSUFFICIENT_FUNDS),

    INSUFFICIENT_BANK_FUNDS(EconomyMessageKey.BANK_INSUFFICIENT_BANK_FUNDS),

    BALANCE_MAX_EXCEEDED(EconomyMessageKey.BALANCE_MAX_EXCEEDED),

    ALREADY_MEMBER(EconomyMessageKey.BANK_ALREADY_MEMBER),

    NOT_MEMBER(EconomyMessageKey.BANK_NOT_MEMBER),

    CANNOT_REMOVE_LEADER(EconomyMessageKey.BANK_CANNOT_REMOVE_LEADER),

    PROVIDER_UNSUPPORTED(EconomyMessageKey.BANK_PROVIDER_UNSUPPORTED);

    private final EconomyMessageKey messageKey;

    BankError(EconomyMessageKey messageKey) {
        this.messageKey = messageKey;
    }

    public EconomyMessageKey messageKey() {
        return messageKey;
    }
}
