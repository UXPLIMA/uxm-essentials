package com.uxplima.uxmessentials.shared.adapter.outbound.claim;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.claim.ClaimPolicy;
import com.uxplima.uxmessentials.shared.application.claim.ClaimPolicySettings;
import com.uxplima.uxmessentials.shared.application.port.ClaimProvider;
import com.uxplima.uxmessentials.shared.application.port.ClaimService;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.claim.ClaimDecision;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ClaimServiceImpl implements ClaimService {

    private final ClaimPolicy policy;

    public ClaimServiceImpl(ClaimProvider provider, ClaimPolicySettings settings) {
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(settings, "settings");
        this.policy = new ClaimPolicy(provider, settings);
    }

    @Override
    public ClaimDecision canPlace(PlayerRef who, Position at) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(at, "at");
        return policy.canPlace(who.uuid(), at.world(), at.blockX(), at.blockZ());
    }

    @Override
    public ClaimDecision canAccess(PlayerRef who, Position at) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(at, "at");
        return policy.canAccess(who.uuid(), at.world(), at.blockX(), at.blockZ());
    }

    @Override
    public ClaimDecision canBePresent(PlayerRef who, Position at) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(at, "at");
        return policy.canBePresent(who.uuid(), at.world(), at.blockX(), at.blockZ());
    }

    @Override
    public boolean isProtected(Position at) {
        Objects.requireNonNull(at, "at");
        return policy.isWithinClaim(at.world(), at.blockX(), at.blockZ());
    }
}
