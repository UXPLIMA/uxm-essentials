package com.uxplima.uxmessentials.economy.domain;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class Loan {

    private final String id;
    private final PlayerRef debtor;
    private final Money principal;
    private final Money remainingAmount;
    private final BigDecimal interestRate;
    private final int remainingInstallments;
    private final Money installmentAmount;
    private final long takenAt;
    private final long nextPaymentAt;

    public Loan(
            String id,
            PlayerRef debtor,
            Money principal,
            Money remainingAmount,
            BigDecimal interestRate,
            int remainingInstallments,
            Money installmentAmount,
            long takenAt,
            long nextPaymentAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.debtor = Objects.requireNonNull(debtor, "debtor");
        this.principal = Objects.requireNonNull(principal, "principal");
        this.remainingAmount = Objects.requireNonNull(remainingAmount, "remainingAmount");
        this.interestRate = Objects.requireNonNull(interestRate, "interestRate");
        this.installmentAmount = Objects.requireNonNull(installmentAmount, "installmentAmount");
        if (interestRate.signum() < 0) {
            throw new IllegalArgumentException("interest rate must not be negative: " + interestRate);
        }
        if (remainingInstallments < 0) {
            throw new IllegalArgumentException("remaining installments must not be negative: " + remainingInstallments);
        }
        requireSameCurrency(principal, remainingAmount, "principal", "remainingAmount");
        requireSameCurrency(principal, installmentAmount, "principal", "installmentAmount");
        this.remainingInstallments = remainingInstallments;
        this.takenAt = takenAt;
        this.nextPaymentAt = nextPaymentAt;
    }

    public static Loan open(
            PlayerRef debtor,
            Money principal,
            Money totalRepayable,
            BigDecimal interestRate,
            int installments,
            Money installmentAmount,
            long takenAt,
            long nextPaymentAt) {
        return new Loan(
                generateId(),
                debtor,
                principal,
                totalRepayable,
                interestRate,
                installments,
                installmentAmount,
                takenAt,
                nextPaymentAt);
    }

    public static String generateId() {
        return UUID.randomUUID().toString();
    }

    public String id() {
        return id;
    }

    public PlayerRef debtor() {
        return debtor;
    }

    public Money principal() {
        return principal;
    }

    public Money remainingAmount() {
        return remainingAmount;
    }

    public BigDecimal interestRate() {
        return interestRate;
    }

    public int remainingInstallments() {
        return remainingInstallments;
    }

    public Money installmentAmount() {
        return installmentAmount;
    }

    public long takenAt() {
        return takenAt;
    }

    public long nextPaymentAt() {
        return nextPaymentAt;
    }

    public Money settlementFor(Money requested) {
        requireSameCurrency(remainingAmount, requested, "remainingAmount", "requested");
        if (requested.isNegative() || requested.isZero()) {
            throw new IllegalArgumentException("a loan payment must be positive");
        }
        return requested.isGreaterThan(remainingAmount) ? remainingAmount : requested;
    }

    public Loan afterPayment(Money paid) {
        Objects.requireNonNull(paid, "paid");
        requireSameCurrency(remainingAmount, paid, "remainingAmount", "paid");
        if (paid.isGreaterThan(remainingAmount)) {
            throw new IllegalArgumentException("a loan payment must not exceed the remaining balance");
        }
        Money nextRemaining = remainingAmount.minus(paid);
        int nextInstallments = nextRemaining.isZero() ? 0 : Math.max(0, remainingInstallments - 1);
        return new Loan(
                id,
                debtor,
                principal,
                nextRemaining,
                interestRate,
                nextInstallments,
                installmentAmount,
                takenAt,
                nextPaymentAt);
    }

    public Loan withNextPayment(long nextPaymentAt) {
        return new Loan(
                id,
                debtor,
                principal,
                remainingAmount,
                interestRate,
                remainingInstallments,
                installmentAmount,
                takenAt,
                nextPaymentAt);
    }

    public boolean isFullyPaid() {
        return remainingAmount.isZero();
    }

    private static void requireSameCurrency(Money a, Money b, String aName, String bName) {
        if (!a.currency().equals(b.currency())) {
            throw new IllegalArgumentException(
                    "currency mismatch: " + aName + " is " + a.currency() + " but " + bName + " is " + b.currency());
        }
    }

    public record CreditScore(PlayerRef player, int score, long lastUpdated) {
        public CreditScore {
            Objects.requireNonNull(player, "player");
            if (score < 0 || score > 1000) {
                throw new IllegalArgumentException("credit score must be between 0 and 1000");
            }
        }
    }
}
