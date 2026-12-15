package com.uxplima.uxmessentials.shared.application.claim;

import com.uxplima.uxmessentials.shared.application.port.ClaimService;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.claim.ClaimDecision;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AlwaysAllowClaimService implements ClaimService {

    @Override
    public ClaimDecision canPlace(PlayerRef who, Position at) {
        return ClaimDecision.ALLOWED;
    }

    @Override
    public ClaimDecision canAccess(PlayerRef who, Position at) {
        return ClaimDecision.ALLOWED;
    }

    @Override
    public boolean isProtected(Position at) {
        return false;
    }
}
