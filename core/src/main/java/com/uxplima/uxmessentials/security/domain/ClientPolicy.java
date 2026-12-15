package com.uxplima.uxmessentials.security.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

public record ClientPolicy(ClientIdMode mode, Set<String> brands) {

    public ClientPolicy(ClientIdMode mode, Set<String> brands) {
        this.mode = Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(brands, "brands");
        this.brands = brands.stream().map(ClientPolicy::normalise).collect(Collectors.toUnmodifiableSet());
    }

    public ClientVerdict judge(@Nullable String brand) {
        boolean listed = brands.contains(normalise(brand));
        return switch (mode) {
            case BLOCK_LIST -> listed ? ClientVerdict.deny() : ClientVerdict.clear();
            case ALLOW_LIST -> listed ? ClientVerdict.clear() : ClientVerdict.deny();
            case FLAG -> listed ? ClientVerdict.flag() : ClientVerdict.clear();
        };
    }

    private static String normalise(@Nullable String raw) {
        return raw == null ? "" : raw.strip().toLowerCase(Locale.ROOT);
    }
}
