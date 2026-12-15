package com.uxplima.uxmessentials.commandcontrol.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class NamespaceBypassRule {

    private final RuleSet rules;
    private final boolean enabled;

    private NamespaceBypassRule(RuleSet rules, boolean enabled) {
        this.rules = rules;
        this.enabled = enabled;
    }

    public static NamespaceBypassRule of(RuleSet rules, boolean enabled) {
        Objects.requireNonNull(rules, "rules");
        return new NamespaceBypassRule(rules, enabled);
    }

    public boolean deniesNamespacedForm(String commandRoot, PlayerFacts facts) {
        Objects.requireNonNull(commandRoot, "commandRoot");
        Objects.requireNonNull(facts, "facts");
        if (!enabled) {
            return false;
        }
        Optional<String> bare = bareRoot(commandRoot);
        return bare.isPresent() && rules.decide(bare.get(), facts) == RuleSet.Decision.DENY;
    }

    public static Optional<String> bareRoot(String commandRoot) {
        Objects.requireNonNull(commandRoot, "commandRoot");
        String trimmed = commandRoot.trim().toLowerCase(Locale.ROOT);
        if (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1);
        }
        int colon = trimmed.indexOf(':');
        if (colon <= 0 || colon == trimmed.length() - 1) {
            return Optional.empty();
        }
        String label = trimmed.substring(colon + 1);
        return label.isBlank() ? Optional.empty() : Optional.of(label);
    }
}
