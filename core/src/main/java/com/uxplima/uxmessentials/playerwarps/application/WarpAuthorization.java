package com.uxplima.uxmessentials.playerwarps.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.playerwarps.application.port.WarpMemberStore;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.WarpCapability;
import com.uxplima.uxmessentials.playerwarps.domain.WarpRole;

public final class WarpAuthorization {

    private final WarpMemberStore members;

    public WarpAuthorization(WarpMemberStore members) {
        this.members = Objects.requireNonNull(members, "members");
    }

    public Optional<WarpRole> roleFor(PlayerWarp warp, UUID actor) {
        Objects.requireNonNull(warp, "warp");
        Objects.requireNonNull(actor, "actor");
        if (warp.owner().uuid().equals(actor)) {
            return Optional.of(WarpRole.OWNER);
        }
        return warp.id().flatMap(id -> members.roleOf(id, actor));
    }

    public boolean allows(PlayerWarp warp, UUID actor, WarpCapability capability) {
        Objects.requireNonNull(capability, "capability");
        return roleFor(warp, actor).map(role -> role.can(capability)).orElse(false);
    }
}
