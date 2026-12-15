package com.uxplima.uxmessentials.economy.domain;

public enum TransferError {
    INSUFFICIENT_FUNDS(EconomyMessageKey.PAY_INSUFFICIENT),

    SELF_TRANSFER(EconomyMessageKey.PAY_SELF),

    BELOW_MINIMUM(EconomyMessageKey.PAY_BELOW_MINIMUM),

    TARGET_DISABLED(EconomyMessageKey.PAY_TARGET_DISABLED),

    BALANCE_MAX_EXCEEDED(EconomyMessageKey.BALANCE_MAX_EXCEEDED),

    CURRENCY_UNSUPPORTED(EconomyMessageKey.CURRENCY_UNSUPPORTED),

    CURRENCY_TRANSFER_DISABLED(EconomyMessageKey.PAY_CURRENCY_DISABLED),

    PHYSICAL_INVENTORY_FULL(EconomyMessageKey.PHYSICAL_INVENTORY_FULL),

    PLAYER_OFFLINE(EconomyMessageKey.PHYSICAL_PLAYER_OFFLINE);

    private final EconomyMessageKey messageKey;

    TransferError(EconomyMessageKey messageKey) {
        this.messageKey = messageKey;
    }

    public EconomyMessageKey messageKey() {
        return messageKey;
    }
}
