package com.uxplima.uxmessentials.warps.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.warps.application.port.WarpEconomy;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpCost;
import com.uxplima.uxmessentials.warps.domain.WarpError;
import com.uxplima.uxmessentials.warps.domain.WarpName;

public final class WarpAccess {

    private final Permissions permissions;
    private final Optional<WarpEconomy> economy;

    public WarpAccess(Permissions permissions, Optional<WarpEconomy> economy) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.economy = Objects.requireNonNull(economy, "economy");
    }

    public static String useNode(WarpName name) {
        Objects.requireNonNull(name, "name");
        return DestinationPermissions.warpUse(name.value());
    }

    public boolean permits(PlayerRef who, Warp warp) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(warp, "warp");
        if (!permissions.has(who, useNode(warp.name()))) {
            return false;
        }
        return warp.requiredPermission().map(node -> permissions.has(who, node)).orElse(true);
    }

    public Result<Optional<WarpCost>, WarpError> charge(PlayerRef who, Warp warp) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(warp, "warp");
        if (!warp.hasCost() || economy.isEmpty()) {
            return Result.ok(Optional.empty());
        }
        WarpCost cost = warp.cost();
        Optional<String> takenIn = economy.get().debit(who, cost.amount(), cost.currencyId());
        if (takenIn.isEmpty()) {
            return Result.err(WarpError.CANNOT_AFFORD);
        }
        return Result.ok(Optional.of(WarpCost.of(cost.amount(), takenIn.get())));
    }

    public boolean refund(PlayerRef who, WarpCost cost) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(cost, "cost");
        return economy.isPresent() && economy.get().refund(who, cost.amount(), cost.currencyId());
    }
}
