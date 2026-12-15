package com.uxplima.uxmessentials.moderation.application;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.permission.EnforcementPermissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ModerationGuard {

    public static final String EXEMPT_NODE = EnforcementPermissions.MODERATION_EXEMPT;

    private final Permissions permissions;

    public ModerationGuard(Permissions permissions) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
    }

    public boolean isExempt(PlayerRef target) {
        Objects.requireNonNull(target, "target");
        return permissions.has(target, EXEMPT_NODE);
    }
}
