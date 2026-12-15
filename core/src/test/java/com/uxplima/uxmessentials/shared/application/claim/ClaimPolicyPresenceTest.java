package com.uxplima.uxmessentials.shared.application.claim;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.port.ClaimProvider;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.shared.domain.claim.ClaimDecision;
import org.junit.jupiter.api.Test;

class ClaimPolicyPresenceTest {

    private static final WorldRef WORLD = new WorldRef(new UUID(0L, 1L), "world");
    private static final UUID VISITOR = new UUID(0L, 2L);
    private static final ClaimPolicySettings SETTINGS = new ClaimPolicySettings(false, true, 0, true, false);

    @Test
    void aPublicRegionThatTrustsNobodyLetsAVisitorStandInIt() {
        ClaimPolicy policy = new ClaimPolicy(provider(Set.of()), SETTINGS);

        assertThat(policy.canBePresent(VISITOR, WORLD, 0, 0)).isEqualTo(ClaimDecision.ALLOWED);
        assertThat(policy.canAccess(VISITOR, WORLD, 0, 0)).isEqualTo(ClaimDecision.DENIED_ACCESS);
    }

    @Test
    void aClaimThatBansAVisitorKeepsThemOut() {
        ClaimPolicy policy = new ClaimPolicy(provider(Set.of(VISITOR)), SETTINGS);

        assertThat(policy.canBePresent(VISITOR, WORLD, 0, 0)).isEqualTo(ClaimDecision.DENIED_ACCESS);
    }

    private static ClaimProvider provider(Set<UUID> banned) {
        ClaimProvider.ClaimLookup lookup = new ClaimProvider.ClaimLookup() {
            @Override
            public boolean isTrusted(UUID player) {
                return false;
            }

            @Override
            public boolean isBanned(UUID player) {
                return banned.contains(player);
            }
        };
        return new ClaimProvider() {
            @Override
            public boolean active() {
                return true;
            }

            @Override
            public Optional<ClaimLookup> claimAt(WorldRef world, int blockX, int blockZ) {
                return Optional.of(lookup);
            }
        };
    }
}
