package com.uxplima.uxmessentials.shared.display;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public final class ConditionTargets {

    private static final String WORLD_PREFIX = "world:";
    private static final String PERMISSION_PREFIX = "permission:";
    private static final String JOIN = " && ";

    private ConditionTargets() {}

    public static Optional<String> world(String condition) {
        return atomValue(condition, WORLD_PREFIX);
    }

    public static Optional<String> permission(String condition) {
        return atomValue(condition, PERMISSION_PREFIX);
    }

    public static String withWorld(String condition, @Nullable String world) {
        return recompose(permission(condition).orElse(null), normalise(world));
    }

    public static String withPermission(String condition, @Nullable String permission) {
        return recompose(normalise(permission), world(condition).orElse(null));
    }

    private static Optional<String> atomValue(String condition, String prefix) {
        for (String atom : split(condition)) {
            String trimmed = atom.trim();
            if (trimmed.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                String value = trimmed.substring(prefix.length()).trim();
                if (!value.isEmpty()) {
                    return Optional.of(value);
                }
            }
        }
        return Optional.empty();
    }

    private static String recompose(@Nullable String permission, @Nullable String world) {
        List<String> atoms = new ArrayList<>();
        if (permission != null) {
            atoms.add(PERMISSION_PREFIX + permission);
        }
        if (world != null) {
            atoms.add(WORLD_PREFIX + world);
        }
        return String.join(JOIN, atoms);
    }

    private static List<String> split(String condition) {
        List<String> atoms = new ArrayList<>();
        int from = 0;
        int idx;
        while ((idx = condition.indexOf("&&", from)) >= 0) {
            atoms.add(condition.substring(from, idx));
            from = idx + 2;
        }
        atoms.add(condition.substring(from));
        return atoms;
    }

    private static @Nullable String normalise(@Nullable String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
