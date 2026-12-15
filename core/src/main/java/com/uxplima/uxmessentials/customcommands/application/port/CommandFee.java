package com.uxplima.uxmessentials.customcommands.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface CommandFee {

    boolean available();

    boolean canAfford(PlayerRef who, double amount);

    boolean charge(PlayerRef who, double amount);

    String format(double amount);
}
