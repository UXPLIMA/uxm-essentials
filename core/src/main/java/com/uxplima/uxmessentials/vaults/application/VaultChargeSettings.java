package com.uxplima.uxmessentials.vaults.application;

import java.math.BigDecimal;
import java.util.Objects;

public record VaultChargeSettings(BigDecimal costToCreate, BigDecimal costToOpen, BigDecimal refundOnDelete) {

    public VaultChargeSettings {
        Objects.requireNonNull(costToCreate, "costToCreate");
        Objects.requireNonNull(costToOpen, "costToOpen");
        Objects.requireNonNull(refundOnDelete, "refundOnDelete");
        requireNonNegative(costToCreate, "costToCreate");
        requireNonNegative(costToOpen, "costToOpen");
        requireNonNegative(refundOnDelete, "refundOnDelete");
    }

    public static VaultChargeSettings allFree() {
        return new VaultChargeSettings(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public static VaultChargeSettings of(double costToCreate, double costToOpen, double refundOnDelete) {
        return new VaultChargeSettings(nonNegative(costToCreate), nonNegative(costToOpen), nonNegative(refundOnDelete));
    }

    private static BigDecimal nonNegative(double amount) {
        return amount <= 0 ? BigDecimal.ZERO : BigDecimal.valueOf(amount);
    }

    private static void requireNonNegative(BigDecimal amount, String field) {
        if (amount.signum() < 0) {
            throw new IllegalArgumentException(field + " must not be negative: " + amount);
        }
    }
}
