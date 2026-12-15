package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.application.MoneyFormat;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.application.port.MessageSink;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ChargeReceipts {

    private final Messages messages;
    private final MessageSink sink;

    public ChargeReceipts(Messages messages, MessageSink sink) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    public void charged(PlayerRef who, Money amount, MessageKey what) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(what, "what");
        if (amount.amount().signum() <= 0) {
            return;
        }
        String label = messages.fragment(who, what, Map.of());
        String receipt = messages.resolve(
                who, EconomyMessageKey.CHARGED, Map.of("amount", MoneyFormat.withSymbol(amount), "what", label));
        if (receipt.isBlank()) {
            return;
        }
        sink.deliver(who, receipt);
    }
}
