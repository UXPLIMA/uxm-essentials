package com.uxplima.uxmessentials.homes.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.homes.application.port.HomeEconomy;
import com.uxplima.uxmessentials.homes.domain.HomeCost;
import com.uxplima.uxmessentials.homes.domain.HomeError;
import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class HomeCharge {

    private static final String BYPASS_NODE = DestinationPermissions.HOME_BYPASS_COST;

    private final Permissions permissions;
    private final Optional<HomeEconomy> economy;
    private final HomeChargeSettings settings;

    public HomeCharge(Permissions permissions, Optional<HomeEconomy> economy, HomeChargeSettings settings) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public Result<Unit, HomeError> charge(PlayerRef who, HomeChargeKind kind) {
        return chargeExactly(who, kind).map(taken -> Unit.INSTANCE);
    }

    public Result<Optional<HomeCost>, HomeError> chargeExactly(PlayerRef who, HomeChargeKind kind) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kind, "kind");
        HomeCost cost = settings.forKind(kind);
        if (cost.isFree() || economy.isEmpty() || permissions.has(who, BYPASS_NODE)) {
            return Result.ok(Optional.empty());
        }
        Optional<String> takenIn = economy.get().debit(who, cost.amount(), cost.currencyId());
        return takenIn.<Result<Optional<HomeCost>, HomeError>>map(
                        currency -> Result.ok(Optional.of(HomeCost.of(cost.amount(), currency))))
                .orElseGet(() -> Result.err(HomeError.CANNOT_AFFORD));
    }

    public boolean refund(PlayerRef who, HomeCost cost) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(cost, "cost");
        return economy.isPresent() && economy.get().refund(who, cost.amount(), cost.currencyId());
    }
}
