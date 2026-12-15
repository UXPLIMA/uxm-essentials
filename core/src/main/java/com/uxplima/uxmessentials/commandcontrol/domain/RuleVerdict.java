package com.uxplima.uxmessentials.commandcontrol.domain;

import java.util.Objects;
import java.util.Optional;

public record RuleVerdict(
        String commandRoot,
        RuleMode mode,
        RuleSet.Decision decision,
        RuleVerdict.Reason reason,
        Optional<String> group) {

    public enum Reason {
        BYPASS,
        LISTED,
        UNLISTED
    }

    public RuleVerdict {
        Objects.requireNonNull(commandRoot, "commandRoot");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(decision, "decision");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(group, "group");
    }

    public boolean allowed() {
        return decision == RuleSet.Decision.ALLOW;
    }
}
