package com.uxplima.uxmessentials.security.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.NameCase;
import org.jspecify.annotations.Nullable;

public final class OperatorList {

    private static final OperatorList OFF = new OperatorList(false, Set.of(), Set.of());

    private final boolean enabled;
    private final Set<String> names;
    private final Set<String> lowerNames;
    private final Set<UUID> ids;

    private OperatorList(boolean enabled, Set<String> names, Set<UUID> ids) {
        this.enabled = enabled;
        this.names = names;
        Set<String> lower = new HashSet<>();
        for (String name : names) {
            lower.add(name.toLowerCase(Locale.ROOT));
        }
        this.lowerNames = Set.copyOf(lower);
        this.ids = ids;
    }

    public static OperatorList of(boolean enabled, List<String> entries) {
        Objects.requireNonNull(entries, "entries");
        if (!enabled) {
            return OFF;
        }
        Set<String> names = new HashSet<>();
        Set<UUID> ids = new HashSet<>();
        for (String entry : entries) {
            if (entry == null || entry.isBlank()) {
                continue;
            }
            String trimmed = entry.strip();
            UUID id = uuid(trimmed);
            if (id != null) {
                ids.add(id);
            } else {
                names.add(trimmed);
            }
        }
        return new OperatorList(true, Set.copyOf(names), Set.copyOf(ids));
    }

    public boolean enabled() {
        return enabled;
    }

    public boolean permits(@Nullable UUID id, @Nullable String name, NameCase nameCase) {
        Objects.requireNonNull(nameCase, "nameCase");
        if (!enabled) {
            return true;
        }
        if (id != null && ids.contains(id)) {
            return true;
        }
        if (name == null) {
            return false;
        }
        return nameCase == NameCase.SENSITIVE
                ? names.contains(name)
                : lowerNames.contains(name.toLowerCase(Locale.ROOT));
    }

    private static @Nullable UUID uuid(String text) {
        if (text.length() != 36) {
            return null;
        }
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException notUuid) {
            return null;
        }
    }
}
