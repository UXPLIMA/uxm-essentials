package com.uxplima.uxmessentials.shared.application.claim;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.port.ClaimProvider;
import com.uxplima.uxmessentials.shared.application.port.ClaimProvider.ClaimLookup;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.shared.domain.claim.ClaimDecision;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ClaimPolicy {

    private final ClaimProvider provider;
    private final ClaimPolicySettings settings;

    public ClaimPolicy(ClaimProvider provider, ClaimPolicySettings settings) {
        this.provider = Objects.requireNonNull(provider, "provider");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public ClaimDecision canPlace(UUID player, WorldRef world, int blockX, int blockZ) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(world, "world");

        if (!provider.active()) {
            return ClaimDecision.ALLOWED;
        }

        Optional<ClaimLookup> claimOpt = provider.claimAt(world, blockX, blockZ);
        if (claimOpt.isPresent()) {
            return withinClaimPlacement(claimOpt.get(), player);
        }

        if (settings.requireClaim()) {
            return ClaimDecision.DENIED_REQUIRED;
        }

        int distance = settings.foreignChunkDistance();
        if (distance > 0) {
            return checkProximity(player, world, blockX, blockZ, distance);
        }

        return ClaimDecision.ALLOWED;
    }

    private ClaimDecision withinClaimPlacement(ClaimLookup lookup, UUID player) {
        if (lookup.isBanned(player)) {
            return ClaimDecision.DENIED_ACCESS;
        }
        if (permitted(lookup, player)) {
            return ClaimDecision.ALLOWED;
        }
        return settings.blockForeignClaims() ? ClaimDecision.DENIED_FOREIGN : ClaimDecision.ALLOWED;
    }

    public ClaimDecision canAccess(UUID player, WorldRef world, int blockX, int blockZ) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(world, "world");

        if (!provider.active()) {
            return ClaimDecision.ALLOWED;
        }

        if (!settings.checkTeleportAccess()) {
            return ClaimDecision.ALLOWED;
        }

        Optional<ClaimLookup> claimOpt = provider.claimAt(world, blockX, blockZ);
        if (claimOpt.isEmpty()) {
            return ClaimDecision.ALLOWED;
        }

        ClaimLookup lookup = claimOpt.get();
        if (lookup.isBanned(player)) {
            return ClaimDecision.DENIED_ACCESS;
        }
        return lookup.isTrusted(player) ? ClaimDecision.ALLOWED : ClaimDecision.DENIED_ACCESS;
    }

    public ClaimDecision canBePresent(UUID player, WorldRef world, int blockX, int blockZ) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(world, "world");
        if (!provider.active()) {
            return ClaimDecision.ALLOWED;
        }
        return provider.claimAt(world, blockX, blockZ)
                .filter(lookup -> lookup.isBanned(player))
                .map(banned -> ClaimDecision.DENIED_ACCESS)
                .orElse(ClaimDecision.ALLOWED);
    }

    public boolean isWithinClaim(WorldRef world, int blockX, int blockZ) {
        Objects.requireNonNull(world, "world");
        return provider.active() && provider.claimAt(world, blockX, blockZ).isPresent();
    }

    private ClaimDecision checkProximity(UUID player, WorldRef world, int blockX, int blockZ, int distance) {
        int baseChunkX = blockX >> 4;
        int baseChunkZ = blockZ >> 4;

        for (int dx = -distance; dx <= distance; dx++) {
            for (int dz = -distance; dz <= distance; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                int sampleX = (baseChunkX + dx) << 4;
                int sampleZ = (baseChunkZ + dz) << 4;
                Optional<ClaimLookup> nearby = provider.claimAt(world, sampleX, sampleZ);
                if (nearby.isPresent() && !permitted(nearby.get(), player)) {
                    return ClaimDecision.DENIED_TOO_CLOSE;
                }
            }
        }

        return ClaimDecision.ALLOWED;
    }

    private boolean permitted(ClaimLookup lookup, UUID player) {
        return settings.ownerOnly() ? lookup.isOwner(player) : lookup.isTrusted(player);
    }
}
