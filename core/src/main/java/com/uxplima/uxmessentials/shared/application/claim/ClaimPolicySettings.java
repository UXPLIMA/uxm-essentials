package com.uxplima.uxmessentials.shared.application.claim;

import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record ClaimPolicySettings(
        boolean requireClaim,
        boolean blockForeignClaims,
        int foreignChunkDistance,
        boolean checkTeleportAccess,
        boolean ownerOnly) {

    public ClaimPolicySettings {
        if (foreignChunkDistance < 0) {
            throw new IllegalArgumentException("foreignChunkDistance must be >= 0, got " + foreignChunkDistance);
        }
    }

    public ClaimPolicySettings(
            boolean requireClaim, boolean blockForeignClaims, int foreignChunkDistance, boolean checkTeleportAccess) {
        this(requireClaim, blockForeignClaims, foreignChunkDistance, checkTeleportAccess, false);
    }

    public static ClaimPolicySettings defaults() {
        return new ClaimPolicySettings(false, false, 0, false, false);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClaimPolicySettings that)) return false;
        return requireClaim == that.requireClaim
                && blockForeignClaims == that.blockForeignClaims
                && foreignChunkDistance == that.foreignChunkDistance
                && checkTeleportAccess == that.checkTeleportAccess
                && ownerOnly == that.ownerOnly;
    }

    @Override
    public int hashCode() {
        return Objects.hash(requireClaim, blockForeignClaims, foreignChunkDistance, checkTeleportAccess, ownerOnly);
    }
}
