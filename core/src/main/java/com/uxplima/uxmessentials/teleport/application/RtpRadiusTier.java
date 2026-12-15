package com.uxplima.uxmessentials.teleport.application;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.permission.TeleportPermissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaFamily;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaResult;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.domain.SafeSearchArea;

public final class RtpRadiusTier {

    public static final QuotaFamily FAMILY = QuotaFamily.quota(TeleportPermissions.RTP_RADIUS);

    private static final long NO_TIER = Long.MIN_VALUE;

    private final Permissions permissions;

    public RtpRadiusTier(Permissions permissions) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
    }

    public SafeSearchArea clamp(PlayerRef who, SafeSearchArea base) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(base, "base");
        QuotaResult resolved = permissions.resolveQuota(who, FAMILY, null, NO_TIER);
        if (resolved.isUnlimited()) {
            return base;
        }
        long tier = resolved.orElse(NO_TIER);
        if (tier == NO_TIER || tier >= base.configuredMaxRadius()) {
            return base;
        }
        return base.withConfiguredMaxRadius((double) tier);
    }
}
