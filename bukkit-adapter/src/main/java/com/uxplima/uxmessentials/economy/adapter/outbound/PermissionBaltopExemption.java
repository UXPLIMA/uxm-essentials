package com.uxplima.uxmessentials.economy.adapter.outbound;

import java.util.Objects;

import com.uxplima.uxmessentials.economy.application.port.BaltopExemption;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PermissionBaltopExemption implements BaltopExemption {

    private final Permissions permissions;
    private final String node;

    public PermissionBaltopExemption(Permissions permissions, String node) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.node = Objects.requireNonNull(node, "node");
    }

    @Override
    public boolean isExempt(PlayerRef owner) {
        return permissions.has(Objects.requireNonNull(owner, "owner"), node);
    }
}
