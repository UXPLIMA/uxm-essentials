package com.uxplima.uxmessentials.economy.domain;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public sealed interface TransferResult
        permits TransferResult.Allow, TransferResult.InsufficientFunds, TransferResult.DenyWith {

    boolean isOk();

    static Allow allow(Transaction debit, Transaction credit) {
        return new Allow(debit, credit);
    }

    static InsufficientFunds insufficientFunds(Money required, Money available) {
        return new InsufficientFunds(required, available);
    }

    static DenyWith denyWith(MessageKey reason) {
        return new DenyWith(reason);
    }

    record Allow(Transaction debit, Transaction credit) implements TransferResult {

        public Allow {
            Objects.requireNonNull(debit, "debit");
            Objects.requireNonNull(credit, "credit");
        }

        @Override
        public boolean isOk() {
            return true;
        }
    }

    record InsufficientFunds(Money required, Money available) implements TransferResult {

        public InsufficientFunds {
            Objects.requireNonNull(required, "required");
            Objects.requireNonNull(available, "available");
        }

        @Override
        public boolean isOk() {
            return false;
        }
    }

    record DenyWith(MessageKey reason) implements TransferResult {

        public DenyWith {
            Objects.requireNonNull(reason, "reason");
        }

        @Override
        public boolean isOk() {
            return false;
        }
    }
}
