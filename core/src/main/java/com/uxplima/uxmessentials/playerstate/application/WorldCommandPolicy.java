package com.uxplima.uxmessentials.playerstate.application;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class WorldCommandPolicy {

    public static final String WILDCARD_WORLD = "*";

    private final Map<String, Set<String>> blockedByWorld;
    private final Set<String> blockedEverywhere;

    public WorldCommandPolicy(Map<String, ? extends Collection<String>> blockedByWorld) {
        Objects.requireNonNull(blockedByWorld, "blockedByWorld");
        Map<String, Set<String>> byWorld = new HashMap<>();
        Set<String> everywhere = Set.of();
        for (Map.Entry<String, ? extends Collection<String>> entry : blockedByWorld.entrySet()) {
            String world = entry.getKey();
            if (world == null) {
                continue;
            }
            Set<String> labels = normalizeLabels(entry.getValue());
            if (labels.isEmpty()) {
                continue;
            }
            if (WILDCARD_WORLD.equals(world.trim())) {
                everywhere = labels;
            } else {
                byWorld.put(world.toLowerCase(Locale.ROOT), labels);
            }
        }
        this.blockedByWorld = Map.copyOf(byWorld);
        this.blockedEverywhere = everywhere;
    }

    public boolean isBlocked(String world, String label) {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(label, "label");
        String wanted = normalizeLabel(label);
        if (wanted.isEmpty()) {
            return false;
        }
        if (blockedEverywhere.contains(wanted)) {
            return true;
        }
        Set<String> here = blockedByWorld.get(world.toLowerCase(Locale.ROOT));
        return here != null && here.contains(wanted);
    }

    public boolean isEmpty() {
        return blockedByWorld.isEmpty() && blockedEverywhere.isEmpty();
    }

    private static Set<String> normalizeLabels(Collection<String> labels) {
        if (labels == null) {
            return Set.of();
        }
        Set<String> out = new HashSet<>();
        for (String label : labels) {
            if (label == null) {
                continue;
            }
            String normalized = normalizeLabel(label);
            if (!normalized.isEmpty()) {
                out.add(normalized);
            }
        }
        return Set.copyOf(out);
    }

    private static String normalizeLabel(String label) {
        String trimmed = label.trim();
        if (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1);
        }
        int colon = trimmed.indexOf(':');
        if (colon >= 0) {
            trimmed = trimmed.substring(colon + 1);
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }
}
