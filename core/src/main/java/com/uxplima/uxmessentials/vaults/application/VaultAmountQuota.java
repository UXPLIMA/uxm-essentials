package com.uxplima.uxmessentials.vaults.application;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaFamily;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaResult;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vaults.domain.VaultAmount;

public final class VaultAmountQuota {

    public static final QuotaFamily FAMILY = QuotaFamily.quota(DestinationPermissions.VAULT_AMOUNT);

    private final Permissions permissions;
    private final int configDefault;

    public VaultAmountQuota(Permissions permissions, int configDefault) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        if (configDefault < 0) {
            throw new IllegalArgumentException("default vault amount must not be negative: " + configDefault);
        }
        this.configDefault = configDefault;
    }

    public VaultAmount resolve(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        QuotaResult resolved = permissions.resolveQuota(owner, FAMILY, null, configDefault);
        if (resolved.isUnlimited()) {
            return VaultAmount.noLimit();
        }
        long value = resolved.orElse(configDefault);
        return VaultAmount.of(Math.toIntExact(Math.max(0, value)));
    }
}
