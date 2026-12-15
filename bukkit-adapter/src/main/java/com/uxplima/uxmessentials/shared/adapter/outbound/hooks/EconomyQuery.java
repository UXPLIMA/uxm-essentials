package com.uxplima.uxmessentials.shared.adapter.outbound.hooks;

import java.util.Objects;
import java.util.UUID;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface EconomyQuery {

    boolean available();

    double balance(UUID player);

    boolean has(UUID player, double amount);

    boolean withdraw(UUID player, double amount);

    boolean deposit(UUID player, double amount);

    String format(double amount);

    EconomyQuery ABSENT = new EconomyQuery() {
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
            return Double.toString(amount);
        }
    };
}
