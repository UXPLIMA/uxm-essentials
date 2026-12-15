package com.uxplima.uxmessentials.npc.application;

import java.util.Objects;

import com.uxplima.uxmessentials.npc.domain.NpcLimit;
import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaFamily;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaResult;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class NpcQuota {

    private static final String NODE = ContentPermissions.NPC_LIMIT;

    private final Permissions permissions;
    private final QuotaFamily family;
    private final int configDefault;

    public NpcQuota(Permissions permissions, int configDefault) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        if (configDefault < -1) {
            throw new IllegalArgumentException(
                    "default npc limit must be -1 (unlimited) or non-negative: " + configDefault);
        }
        this.configDefault = configDefault;
        this.family = QuotaFamily.quota(NODE);
    }

    public NpcLimit resolve(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        QuotaResult resolved = permissions.resolveQuota(owner, family, null, configDefault);
        if (resolved.isUnlimited()) {
            return NpcLimit.noLimit();
        }
        return NpcLimit.of(Math.toIntExact(Math.max(0, resolved.orElse(configDefault))));
    }
}
