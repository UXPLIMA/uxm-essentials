package com.uxplima.uxmessentials.migration;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public enum ConflictPolicy {
    SKIP,
    OVERWRITE,
    MERGE;

    public static ConflictPolicy defaultPolicy() {
        return SKIP;
    }

    public static Optional<ConflictPolicy> parse(String raw) {
        Objects.requireNonNull(raw, "raw");
        return switch (raw.strip().toLowerCase(Locale.ROOT)) {
            case "skip" -> Optional.of(SKIP);
            case "overwrite" -> Optional.of(OVERWRITE);
            case "merge" -> Optional.of(MERGE);
            default -> Optional.empty();
        };
    }
}
