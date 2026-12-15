package com.uxplima.uxmessentials.economy.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;

public final class EconomyNotifier {

    private final Notifier notifier;
    private final AmountFormat amountFormat;

    public EconomyNotifier(Messages messages, MessageSink sink) {
        this(messages, sink, AmountFormat.FULL);
    }

    public EconomyNotifier(Messages messages, MessageSink sink, AmountFormat amountFormat) {
        this.notifier = new Notifier(messages, sink);
        this.amountFormat = Objects.requireNonNull(amountFormat, "amountFormat");
    }

    public void send(PlayerRef viewer, MessageKey key, Map<String, String> placeholders) {
        notifier.send(viewer, key, placeholders);
    }

    public void send(PlayerRef viewer, MessageKey key) {
        notifier.send(viewer, key);
    }

    public void send(PlayerRef viewer, MessageLine line) {
        notifier.send(viewer, line);
    }

    public String amount(Money money) {
        return MoneyFormat.withSymbol(money, amountFormat);
    }

    public String amounts(java.util.Collection<Money> amounts) {
        Objects.requireNonNull(amounts, "amounts");
        java.util.List<String> rendered = new java.util.ArrayList<>();
        for (Money money : amounts) {
            rendered.add(MoneyFormat.withSymbol(money, amountFormat));
        }
        return String.join(", ", rendered);
    }
}
