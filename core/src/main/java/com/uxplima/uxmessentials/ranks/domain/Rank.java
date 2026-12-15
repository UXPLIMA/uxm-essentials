package com.uxplima.uxmessentials.ranks.domain;

import java.util.List;
import java.util.Objects;

public record Rank(
        RankId id, int order, String displayName, long cost, List<String> requirements, List<String> actions) {

    public Rank {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(requirements, "requirements");
        Objects.requireNonNull(actions, "actions");
        if (cost < 0) {
            throw new IllegalArgumentException("rank cost must not be negative: " + cost);
        }
        requirements = List.copyOf(requirements);
        actions = List.copyOf(actions);
    }
}
