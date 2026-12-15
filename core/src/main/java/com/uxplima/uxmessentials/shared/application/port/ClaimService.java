package com.uxplima.uxmessentials.shared.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.claim.ClaimDecision;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface ClaimService {

    ClaimDecision canPlace(PlayerRef who, Position at);

    ClaimDecision canAccess(PlayerRef who, Position at);

    default ClaimDecision canBePresent(PlayerRef who, Position at) {
        return canAccess(who, at);
    }

    default boolean isProtected(Position at) {
        return false;
    }
}
