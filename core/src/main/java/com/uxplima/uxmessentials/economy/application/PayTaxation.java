package com.uxplima.uxmessentials.economy.application;

import java.util.Objects;

import com.uxplima.uxmessentials.economy.application.port.TaxExemption;
import com.uxplima.uxmessentials.economy.application.port.TaxSink;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class PayTaxation {

    private final TaxPolicy policy;
    private final TaxSink sink;
    private final TaxExemption exemption;

    public PayTaxation(TaxPolicy policy, TaxSink sink, TaxExemption exemption) {
        this.policy = Objects.requireNonNull(policy, "policy");
        this.sink = Objects.requireNonNull(sink, "sink");
        this.exemption = Objects.requireNonNull(exemption, "exemption");
    }

    public static PayTaxation none() {
        return new PayTaxation(TaxPolicy.disabled(), (receiver, tax) -> {}, payer -> false);
    }

    public Money collect(PlayerRef payer, PlayerRef receiver, Money gross) {
        Objects.requireNonNull(payer, "payer");
        Objects.requireNonNull(receiver, "receiver");
        Objects.requireNonNull(gross, "gross");
        if (exemption.isExempt(payer)) {
            return Money.zero(gross.currency());
        }
        Money tax = policy.tax(gross);
        if (tax.isZero()) {
            return tax;
        }
        sink.route(receiver, tax);
        return tax;
    }
}
