package com.uxplima.uxmessentials.playerstate.adapter.inbound.gui;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.permission.PlayerstatePermissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record OthersGate(Permissions permissions, String othersNode) {

    public OthersGate {
        Objects.requireNonNull(permissions, "permissions");
        Objects.requireNonNull(othersNode, "othersNode");
    }

    public boolean allows(PlayerRef viewer, PlayerRef target) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");
        return viewer.uuid().equals(target.uuid())
                || permissions.has(viewer, othersNode)
                || permissions.has(viewer, PlayerstatePermissions.PLAYERSTATE_OTHERS);
    }
}
