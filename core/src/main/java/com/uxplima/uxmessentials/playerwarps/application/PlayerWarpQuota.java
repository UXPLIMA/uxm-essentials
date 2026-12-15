package com.uxplima.uxmessentials.playerwarps.application;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpLimit;
import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaFamily;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaResult;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.WorldRef;

public final class PlayerWarpQuota {

    public static final QuotaFamily FAMILY = QuotaFamily.quota(DestinationPermissions.PWARP_LIMIT);

    private static final long NO_NODE = Long.MIN_VALUE;

    private final Permissions permissions;
    private final int configDefault;

    public PlayerWarpQuota(Permissions permissions, int configDefault) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        if (configDefault < 0) {
            throw new IllegalArgumentException("default player warp limit must not be negative: " + configDefault);
        }
        this.configDefault = configDefault;
    }

    public PlayerWarpLimit resolve(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        QuotaResult resolved = permissions.resolveQuota(owner, FAMILY, null, configDefault);
        if (resolved.isUnlimited()) {
            return PlayerWarpLimit.noLimit();
        }
        long value = resolved.orElse(configDefault);
        return PlayerWarpLimit.of(Math.toIntExact(Math.max(0, value)));
    }

    public Optional<PlayerWarpLimit> inWorld(PlayerRef owner, WorldRef world) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(world, "world");
        QuotaFamily family = QuotaFamily.quota(
                DestinationPermissions.pwarpWorldLimit(world.name().toLowerCase(Locale.ROOT)));
        QuotaResult resolved = permissions.resolveQuota(owner, family, null, NO_NODE);
        if (resolved.isUnlimited()) {
            return Optional.of(PlayerWarpLimit.noLimit());
        }
        long value = resolved.orElse(NO_NODE);
        if (value == NO_NODE) {
            return Optional.empty();
        }
        return Optional.of(PlayerWarpLimit.of(Math.clamp(value, 0, Integer.MAX_VALUE)));
    }
}
