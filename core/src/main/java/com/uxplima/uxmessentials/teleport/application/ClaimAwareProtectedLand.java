package com.uxplima.uxmessentials.teleport.application;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ClaimService;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.teleport.application.port.ProtectedLand;

public final class ClaimAwareProtectedLand implements ProtectedLand {

    private final ClaimService claims;
    private final ProtectedLand regions;
    private final boolean respectClaims;
    private final boolean respectWorldguard;

    public ClaimAwareProtectedLand(
            ClaimService claims, ProtectedLand regions, boolean respectClaims, boolean respectWorldguard) {
        this.claims = Objects.requireNonNull(claims, "claims");
        this.regions = Objects.requireNonNull(regions, "regions");
        this.respectClaims = respectClaims;
        this.respectWorldguard = respectWorldguard;
    }

    @Override
    public boolean isProtected(Position where) {
        Objects.requireNonNull(where, "where");
        if (respectClaims && claims.isProtected(where)) {
            return true;
        }
        return respectWorldguard && regions.isProtected(where);
    }
}
