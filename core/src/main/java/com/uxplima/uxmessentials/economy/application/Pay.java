package com.uxplima.uxmessentials.economy.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.application.port.PayPreferences;
import com.uxplima.uxmessentials.economy.application.port.PendingPayRegistry;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.EconomyReason;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.PendingPay;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.economy.domain.TransferResult;
import com.uxplima.uxmessentials.shared.application.port.PlayerNotices;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;

public final class Pay {

    private final EconomyProvider economy;
    private final PayPreferences preferences;
    private final PendingPayRegistry pending;
    private final EconomyNotifier notifier;
    private final PlayerNotices payees;
    private final PayTaxation taxation;
    private final Clock clock;

    public Pay(
            EconomyProvider economy,
            PayPreferences preferences,
            PendingPayRegistry pending,
            EconomyNotifier notifier,
            PlayerNotices payees,
            PayTaxation taxation,
            Clock clock) {
        this.economy = Objects.requireNonNull(economy, "economy");
        this.preferences = Objects.requireNonNull(preferences, "preferences");
        this.pending = Objects.requireNonNull(pending, "pending");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.payees = Objects.requireNonNull(payees, "payees");
        this.taxation = Objects.requireNonNull(taxation, "taxation");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public PayOutcome pay(PlayerRef from, PlayerRef to, Money amount) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(amount, "amount");
        Optional<TransferError> gate = gate(from, to, amount);
        if (gate.isPresent()) {
            return reject(from, gate.get(), amount);
        }
        if (amount.currency().requiresConfirm(amount.amount())) {
            return stage(from, to, amount);
        }
        return settle(from, to, amount);
    }

    public Optional<PayOutcome> confirm(PlayerRef payer) {
        Objects.requireNonNull(payer, "payer");
        Optional<PendingPay> staged = pending.take(payer);
        if (staged.isEmpty()) {
            notifier.send(payer, EconomyMessageKey.PAY_CONFIRM_NONE);
            return Optional.empty();
        }
        return Optional.of(revalidate(payer, staged.get()));
    }

    private Optional<TransferError> gate(PlayerRef from, PlayerRef to, Money amount) {
        if (from.equals(to)) {
            return Optional.of(TransferError.SELF_TRANSFER);
        }
        if (!amount.currency().transferAllowed()) {
            return Optional.of(TransferError.CURRENCY_TRANSFER_DISABLED);
        }
        if (amount.amount().compareTo(amount.currency().minPay()) < 0) {
            return Optional.of(TransferError.BELOW_MINIMUM);
        }
        if (!economy.currencies().contains(amount.currency())) {
            return Optional.of(TransferError.CURRENCY_UNSUPPORTED);
        }
        if (!preferences.acceptsPay(to)) {
            return Optional.of(TransferError.TARGET_DISABLED);
        }
        return Optional.empty();
    }

    private PayOutcome stage(PlayerRef from, PlayerRef to, Money amount) {
        pending.stage(new PendingPay(from, to, amount, clock.instant()));
        notifier.send(
                from,
                EconomyMessageKey.PAY_CONFIRM_PROMPT,
                Map.of("player", to.name(), "amount", notifier.amount(amount)));
        return PayOutcome.staged();
    }

    private PayOutcome revalidate(PlayerRef payer, PendingPay staged) {
        Optional<TransferError> gate = gate(payer, staged.target(), staged.amount());
        if (gate.isPresent()) {
            return reject(payer, gate.get(), staged.amount());
        }
        return settle(payer, staged.target(), staged.amount());
    }

    private PayOutcome settle(PlayerRef from, PlayerRef to, Money amount) {
        TransferResult result;
        try {
            result = economy.transfer(from, to, amount);
        } catch (RuntimeException failure) {
            notifier.send(from, SharedMessageKey.COMMAND_ERROR);
            throw failure;
        }
        return switch (result) {
            case TransferResult.Allow ignored -> sent(from, to, amount);
            case TransferResult.InsufficientFunds ignored -> reject(from, TransferError.INSUFFICIENT_FUNDS, amount);
            case TransferResult.DenyWith deny -> deny(from, deny);
        };
    }

    private PayOutcome sent(PlayerRef from, PlayerRef to, Money amount) {
        Money tax = taxation.collect(from, to, amount);
        Money net = amount.minus(tax);
        notifier.send(from, EconomyMessageKey.PAY_SENT, Map.of("player", to.name(), "amount", notifier.amount(amount)));
        if (!tax.isZero()) {
            notifier.send(from, EconomyMessageKey.PAY_TAX_APPLIED, Map.of("amount", notifier.amount(tax)));
        }
        payees.tell(
                to,
                new MessageLine(
                        EconomyMessageKey.PAY_RECEIVED, Map.of("player", from.name(), "amount", notifier.amount(net))));
        return PayOutcome.sent();
    }

    private PayOutcome deny(PlayerRef from, TransferResult.DenyWith deny) {
        notifier.send(from, deny.reason());
        return PayOutcome.rejected(TransferError.CURRENCY_UNSUPPORTED);
    }

    private PayOutcome reject(PlayerRef from, TransferError error, Money amount) {
        notifier.send(from, error.messageKey(), Map.of("amount", notifier.amount(amount)));
        return PayOutcome.rejected(error);
    }

    public static EconomyReason reason() {
        return EconomyReason.PAY;
    }
}
