package com.uxplima.uxmessentials.shared.adapter.outbound.currency;

import java.util.Objects;
import java.util.UUID;

public interface CurrencyProvider {

    String id();

    boolean available();

    double balance(UUID player);

    boolean has(UUID player, double amount);

    boolean withdraw(UUID player, double amount);

    boolean deposit(UUID player, double amount);

    String format(double amount);

    static CurrencyProvider unavailable(String id) {
        return new UnavailableCurrencyProvider(id);
    }

    record UnavailableCurrencyProvider(String id) implements CurrencyProvider {

        public UnavailableCurrencyProvider {
            Objects.requireNonNull(id, "id");
        }

        @Override
        public boolean available() {
            return false;
        }

        @Override
        public double balance(UUID player) {
            Objects.requireNonNull(player, "player");
            return 0;
        }

        @Override
        public boolean has(UUID player, double amount) {
            Objects.requireNonNull(player, "player");
            return false;
        }

        @Override
        public boolean withdraw(UUID player, double amount) {
            Objects.requireNonNull(player, "player");
            return false;
        }

        @Override
        public boolean deposit(UUID player, double amount) {
            Objects.requireNonNull(player, "player");
            return false;
        }

        @Override
        public String format(double amount) {
            return CurrencyAmounts.plain(amount);
        }
    }
}
