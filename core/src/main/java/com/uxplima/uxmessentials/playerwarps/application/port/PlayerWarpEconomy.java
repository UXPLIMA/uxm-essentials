package com.uxplima.uxmessentials.playerwarps.application.port;

import java.math.BigDecimal;

import com.uxplima.uxmessentials.playerwarps.domain.ChargeError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public interface PlayerWarpEconomy {

    Result<String, ChargeError> charge(PlayerRef payer, BigDecimal price, String currencyId);

    Result<Unit, ChargeError> accrue(PlayerWarpId warp, BigDecimal price, String currencyId);

    boolean canAfford(PlayerRef who, BigDecimal amount, String currencyId);

    Result<Unit, ChargeError> withdraw(PlayerWarpId warp, PlayerRef to);

    default boolean canPayOutOffline(PlayerWarpId warp) {
        return false;
    }

    Result<Unit, ChargeError> collectRent(PlayerWarpId warp, PlayerRef owner, BigDecimal amount, String currencyId);

    Result<Unit, ChargeError> refund(PlayerRef to, BigDecimal amount, String currencyId);

    Result<Unit, ChargeError> chargeOwner(PlayerRef owner, BigDecimal amount, String currencyId);
}
