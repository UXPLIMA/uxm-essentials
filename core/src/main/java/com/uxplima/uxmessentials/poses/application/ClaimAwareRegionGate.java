package com.uxplima.uxmessentials.poses.application;

import java.util.Objects;

import com.uxplima.uxmessentials.poses.application.port.PoseRegionFlags;
import com.uxplima.uxmessentials.poses.application.port.PoseRegionGate;
import com.uxplima.uxmessentials.poses.domain.PoseType;
import com.uxplima.uxmessentials.shared.application.port.ClaimService;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public final class ClaimAwareRegionGate implements PoseRegionGate {

    private final ClaimService claims;
    private final PoseRegionFlags flags;
    private final boolean respectClaims;
    private final boolean respectWorldguard;

    public ClaimAwareRegionGate(
            ClaimService claims, PoseRegionFlags flags, boolean respectClaims, boolean respectWorldguard) {
        this.claims = Objects.requireNonNull(claims, "claims");
        this.flags = Objects.requireNonNull(flags, "flags");
        this.respectClaims = respectClaims;
        this.respectWorldguard = respectWorldguard;
    }

    @Override
    public boolean canPose(PlayerRef who, Position where, PoseType type) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(where, "where");
        Objects.requireNonNull(type, "type");
        if (respectClaims && !claims.canBePresent(who, where).allowed()) {
            return false;
        }
        if (respectWorldguard && flags.deniesPose(where, type)) {
            return false;
        }
        return true;
    }
}
