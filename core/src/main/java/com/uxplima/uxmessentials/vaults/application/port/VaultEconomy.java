package com.uxplima.uxmessentials.vaults.application.port;

import java.math.BigDecimal;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface VaultEconomy {

    VaultEconomy NONE = new VaultEconomy() {
        @Override
        public boolean canAfford(PlayerRef who, BigDecimal amount) {
            return true;
        }

        @Override
        public boolean withdraw(PlayerRef who, BigDecimal amount) {
            return true;
        }

        @Override
        public boolean deposit(PlayerRef who, BigDecimal amount, String currencyId) {
            return true;
        }

        @Override
        public String currencyId() {
            return "default";
        }

        @Override
        public BigDecimal denominate(BigDecimal amount) {
            return amount;
        }
    };

    boolean canAfford(PlayerRef who, BigDecimal amount);

    boolean withdraw(PlayerRef who, BigDecimal amount);

    boolean deposit(PlayerRef who, BigDecimal amount, String currencyId);

    String currencyId();

    BigDecimal denominate(BigDecimal amount);
}
