package com.uxplima.uxmessentials.playerstate.adapter.outbound.playerdata;

import java.util.Objects;
import java.util.Set;

public record SaveResult(SaveOutcome outcome, Set<Integer> conflicts) {

    public SaveResult {
        Objects.requireNonNull(outcome, "outcome");
        conflicts = Set.copyOf(conflicts);
    }

    public static SaveResult of(SaveOutcome outcome) {
        return new SaveResult(outcome, Set.of());
    }
}
