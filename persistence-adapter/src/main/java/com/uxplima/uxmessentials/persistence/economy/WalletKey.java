package com.uxplima.uxmessentials.persistence.economy;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

record WalletKey(UUID owner, Currency currency) {

    WalletKey {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(currency, "currency");
    }

    static WalletKey of(PlayerRef owner, Currency currency) {
        return new WalletKey(Objects.requireNonNull(owner, "owner").uuid(), currency);
    }
}
