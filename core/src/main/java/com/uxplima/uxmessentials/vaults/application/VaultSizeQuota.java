package com.uxplima.uxmessentials.vaults.application;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaFamily;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaResult;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vaults.domain.VaultSize;

public final class VaultSizeQuota {

    public static final QuotaFamily FAMILY = QuotaFamily.quota(DestinationPermissions.VAULT_SIZE);

    private final Permissions permissions;
    private final int configDefault;

    public VaultSizeQuota(Permissions permissions, int configDefault) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.configDefault = clampDefault(configDefault);
    }

    public VaultSize resolve(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        QuotaResult resolved = permissions.resolveQuota(owner, FAMILY, null, configDefault);
        long rows = resolved.isUnlimited() ? VaultSize.MAX_ROWS : resolved.orElse(configDefault);
        return VaultSize.ofClamped(rows);
    }

    private static int clampDefault(int configDefault) {
        return Math.max(VaultSize.MIN_ROWS, Math.min(VaultSize.MAX_ROWS, configDefault));
    }
}
