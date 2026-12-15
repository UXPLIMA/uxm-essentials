package com.uxplima.uxmessentials.economy.application.port;

import com.uxplima.uxmessentials.economy.domain.EconomyReason;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface EconomyAudit {

    void credited(PlayerRef owner, Money amount, EconomyReason reason);

    void debited(PlayerRef owner, Money amount, EconomyReason reason);

    void rejected(PlayerRef owner, Money requested, EconomyReason reason);

    void transferred(PlayerRef from, PlayerRef to, Money amount, EconomyReason reason);

    void adminMutation(PlayerRef actor, PlayerRef target, Money amount, EconomyReason reason);

    void bulkMutation(PlayerRef actor, Money amount, int affected, EconomyReason reason);

    void worthSet(PlayerRef actor, String material, Money price);

    void worthCleared(PlayerRef actor, String material);
}
