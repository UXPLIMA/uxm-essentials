package com.uxplima.uxmessentials.moderation.application;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaFamily;
import com.uxplima.uxmessentials.shared.application.port.Permissions.QuotaResult;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class SanctionDurationLimit {

    static final long NO_NODE_FALLBACK = Long.MIN_VALUE;

    static final List<String> KINDS = List.of("ban", "mute");

    private final Permissions permissions;

    public SanctionDurationLimit(Permissions permissions) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
    }

    public Duration cap(PlayerRef actor, String kind, Duration requested) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(requested, "requested");
        QuotaResult resolved = permissions.resolveQuota(actor, family(kind), null, NO_NODE_FALLBACK);
        if (resolved.isUnlimited()) {
            return requested;
        }
        long capSeconds = resolved.orElse(NO_NODE_FALLBACK);
        if (capSeconds < 0) {
            return requested;
        }
        Duration cap = Duration.ofSeconds(capSeconds);
        return requested.compareTo(cap) > 0 ? cap : requested;
    }

    static QuotaFamily family(String kind) {
        return QuotaFamily.quota(EnforcementPermissions.maxDuration(kind));
    }
}
