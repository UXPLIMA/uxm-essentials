package com.uxplima.uxmessentials.shared.application.ledger;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.permission.SharedPermissions;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns.CooldownKind;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns.TierRule;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaFamily;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class CooldownTiers {

    private static final long NO_TIER = Long.MAX_VALUE;

    private CooldownTiers() {}

    public static long readyAt(long nowMillis, long seconds) {
        try {
            return Math.addExact(nowMillis, Math.multiplyExact(seconds, 1000L));
        } catch (ArithmeticException beyondLong) {
            return Long.MAX_VALUE;
        }
    }

    public static long waitSeconds(Permissions permissions, PlayerRef who, CooldownKind kind) {
        Objects.requireNonNull(kind, "kind");
        return resolve(permissions, who, kind.cooldownNode(), kind.defaultSeconds(), kind.tierRule());
    }

    public static long labelWaitSeconds(Permissions permissions, PlayerRef who, String label, long configSeconds) {
        Objects.requireNonNull(label, "label");
        return resolve(permissions, who, SharedPermissions.cooldown(label), configSeconds, TierRule.SET);
    }

    private static long resolve(
            Permissions permissions, PlayerRef who, String tierNode, long configSeconds, TierRule rule) {
        Objects.requireNonNull(permissions, "permissions");
        Objects.requireNonNull(who, "who");
        long held = permissions
                .resolveQuota(who, QuotaFamily.threshold(tierNode), null, NO_TIER)
                .orElse(NO_TIER);
        if (held == NO_TIER) {
            return configSeconds;
        }
        long tier = Math.max(0L, held);
        return rule == TierRule.CAP ? Math.min(tier, configSeconds) : tier;
    }
}
