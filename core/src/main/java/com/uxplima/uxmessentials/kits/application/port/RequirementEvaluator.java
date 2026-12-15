package com.uxplima.uxmessentials.kits.application.port;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.kits.domain.KitRequirement;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface RequirementEvaluator {

    boolean passes(PlayerRef who, KitRequirement requirement);

    default boolean passesAll(PlayerRef who, List<KitRequirement> requirements) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(requirements, "requirements");
        for (KitRequirement requirement : requirements) {
            if (!passes(who, requirement)) {
                return false;
            }
        }
        return true;
    }
}
