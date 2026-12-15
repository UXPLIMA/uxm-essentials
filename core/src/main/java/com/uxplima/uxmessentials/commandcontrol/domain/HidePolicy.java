package com.uxplima.uxmessentials.commandcontrol.domain;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public final class HidePolicy {

    private final boolean enabled;
    private final Set<String> hiddenRoots;
    private final String viewPermission;

    private HidePolicy(boolean enabled, Set<String> hiddenRoots, String viewPermission) {
        this.enabled = enabled;
        this.hiddenRoots = hiddenRoots;
        this.viewPermission = viewPermission;
    }

    public static HidePolicy of(boolean enabled, List<String> hiddenCommands, String viewPermission) {
        Objects.requireNonNull(hiddenCommands, "hiddenCommands");
        if (viewPermission == null || viewPermission.isBlank()) {
            throw new IllegalArgumentException("viewPermission must be non-blank");
        }
        Set<String> roots = new LinkedHashSet<>();
        for (String entry : hiddenCommands) {
            if (entry != null && !entry.isBlank()) {
                roots.add(normalize(entry));
            }
        }
        return new HidePolicy(enabled, Set.copyOf(roots), viewPermission);
    }

    public boolean shouldHide(String commandRoot, PlayerFacts facts) {
        Objects.requireNonNull(commandRoot, "commandRoot");
        Objects.requireNonNull(facts, "facts");
        if (!enabled || facts.hasPermission(viewPermission)) {
            return false;
        }
        return isHiddenCommand(commandRoot);
    }

    public boolean isHiddenCommand(String commandRoot) {
        Objects.requireNonNull(commandRoot, "commandRoot");
        return hiddenRoots.contains(normalize(commandRoot));
    }

    public boolean isActive() {
        return enabled && !hiddenRoots.isEmpty();
    }

    private static String normalize(String label) {
        String trimmed = label.trim().toLowerCase(Locale.ROOT);
        if (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1);
        }
        int colon = trimmed.indexOf(':');
        return colon < 0 ? trimmed : trimmed.substring(colon + 1);
    }
}
