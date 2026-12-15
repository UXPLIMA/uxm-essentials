package com.uxplima.uxmessentials.ranks.application.port;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.ranks.domain.RankRequirement;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface RankRequirementEvaluator {

    boolean passes(PlayerRef who, RankRequirement requirement);

    default boolean passesAll(PlayerRef who, List<RankRequirement> requirements) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(requirements, "requirements");
        for (RankRequirement requirement : requirements) {
            if (!passes(who, requirement)) {
                return false;
            }
        }
        return true;
    }

    default boolean readsStorage(RankRequirement requirement) {
        return false;
    }

    default boolean passesLive(PlayerRef who, List<RankRequirement> requirements) {
        Objects.requireNonNull(requirements, "requirements");
        return passesAll(
                who, requirements.stream().filter(r -> !readsStorage(r)).toList());
    }

    default boolean passesStored(PlayerRef who, List<RankRequirement> requirements) {
        Objects.requireNonNull(requirements, "requirements");
        return passesAll(who, requirements.stream().filter(this::readsStorage).toList());
    }
}
