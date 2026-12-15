package com.uxplima.uxmessentials.economy.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class PayAll {

    private final Pay pay;
    private final EconomyNotifier notifier;

    public PayAll(Pay pay, EconomyNotifier notifier) {
        this.pay = Objects.requireNonNull(pay, "pay");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void payAll(PlayerRef from, List<PlayerRef> recipients, Money amountEach) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(recipients, "recipients");
        Objects.requireNonNull(amountEach, "amountEach");
        int sent = 0;
        for (PlayerRef recipient : recipients) {
            if (payOne(from, recipient, amountEach)) {
                sent++;
            }
        }
        notifier.send(
                from,
                EconomyMessageKey.PAYALL_SENT,
                Map.of("count", Integer.toString(sent), "amount", notifier.amount(amountEach)));
    }

    private boolean payOne(PlayerRef from, PlayerRef recipient, Money amountEach) {
        if (from.equals(recipient)) {
            return false;
        }
        return pay.pay(from, recipient, amountEach).kind() == PayOutcome.Kind.SENT;
    }
}
