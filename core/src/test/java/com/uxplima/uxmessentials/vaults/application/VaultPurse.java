package com.uxplima.uxmessentials.vaults.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vaults.application.port.VaultEconomy;

final class VaultPurse implements VaultEconomy {

    private final Map<String, BigDecimal> balances = new HashMap<>();
    private String charging = "coins";
    private boolean refusesDeposits;
    private final List<String> moves = new ArrayList<>();

    VaultPurse(String balance) {
        balances.put(charging, new BigDecimal(balance));
    }

    void refuseDeposits() {
        refusesDeposits = true;
    }

    void chargeIn(String currency) {
        charging = currency;
    }

    BigDecimal balance() {
        return balance(charging);
    }

    BigDecimal balance(String currency) {
        return balances.getOrDefault(currency, BigDecimal.ZERO);
    }

    List<String> moves() {
        return List.copyOf(moves);
    }

    @Override
    public boolean canAfford(PlayerRef who, BigDecimal amount) {
        return balance().compareTo(amount) >= 0;
    }

    @Override
    public boolean withdraw(PlayerRef who, BigDecimal amount) {
        if (balance().compareTo(amount) < 0) {
            return false;
        }
        balances.put(charging, balance().subtract(amount));
        moves.add("-" + plain(amount));
        return true;
    }

    @Override
    public boolean deposit(PlayerRef who, BigDecimal amount, String currencyId) {
        if (refusesDeposits) {
            return false;
        }
        balances.put(currencyId, balance(currencyId).add(amount));
        moves.add("+" + plain(amount) + " " + currencyId);
        return true;
    }

    @Override
    public String currencyId() {
        return charging;
    }

    @Override
    public BigDecimal denominate(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    private static String plain(BigDecimal amount) {
        return amount.stripTrailingZeros().toPlainString();
    }
}
