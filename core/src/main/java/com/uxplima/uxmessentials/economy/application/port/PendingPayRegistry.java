package com.uxplima.uxmessentials.economy.application.port;

import java.util.Optional;

import com.uxplima.uxmessentials.economy.domain.PendingPay;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PendingPayRegistry {

    void stage(PendingPay pending);

    Optional<PendingPay> peek(PlayerRef payer);

    Optional<PendingPay> take(PlayerRef payer);

    void clear(PlayerRef payer);
}
