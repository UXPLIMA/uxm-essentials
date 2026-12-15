package com.uxplima.uxmessentials.worlds.adapter.outbound;

import java.math.BigDecimal;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.worlds.application.port.WorldEntryFee;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class FreeWorldEntryFee implements WorldEntryFee {

    static final String FREE_CURRENCY = "default";

    @Override
    public boolean canAfford(PlayerRef who, BigDecimal amount) {
        return true;
    }

    @Override
    public boolean charge(PlayerRef who, BigDecimal amount) {
        return true;
    }

    @Override
    public String currencyId() {
        return FREE_CURRENCY;
    }

    @Override
    public boolean refund(PlayerRef who, BigDecimal amount, String currencyId) {
        return amount.signum() == 0;
    }
}
