package com.uxplima.uxmessentials.homes.application;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.homes.domain.HomeLimit;
import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaFamily;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaReduction;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaResult;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.WorldRef;

public final class HomeQuota {

    private static final String NODE = DestinationPermissions.HOME_LIMIT;

    private static final long NO_NODE = Long.MIN_VALUE;

    private final Permissions permissions;
    private final QuotaFamily family;
    private final int configDefault;

    public HomeQuota(Permissions permissions, int configDefault, QuotaReduction limitMode) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        if (configDefault < 0) {
            throw new IllegalArgumentException("default home limit must not be negative: " + configDefault);
        }
        this.configDefault = configDefault;
        Objects.requireNonNull(limitMode, "limitMode");
        this.family = limitMode == QuotaReduction.STACK ? QuotaFamily.stack(NODE) : QuotaFamily.quota(NODE);
    }

    public QuotaFamily family() {
        return family;
    }

    public HomeLimit resolve(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        QuotaResult resolved = permissions.resolveQuota(owner, family, null, configDefault);
        if (resolved.isUnlimited()) {
            return HomeLimit.noLimit();
        }
        long value = resolved.orElse(configDefault);
        return HomeLimit.of(Math.toIntExact(Math.max(0, value)));
    }

    public Optional<HomeLimit> inWorld(PlayerRef owner, WorldRef world) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(world, "world");
        QuotaFamily worldFamily = QuotaFamily.quota(
                DestinationPermissions.homeWorldLimit(world.name().toLowerCase(Locale.ROOT)));
        QuotaResult resolved = permissions.resolveQuota(owner, worldFamily, null, NO_NODE);
        if (resolved.isUnlimited()) {
            return Optional.of(HomeLimit.noLimit());
        }
        long value = resolved.orElse(NO_NODE);
        if (value == NO_NODE) {
            return Optional.empty();
        }
        return Optional.of(HomeLimit.of(Math.clamp(value, 0, Integer.MAX_VALUE)));
    }
}
