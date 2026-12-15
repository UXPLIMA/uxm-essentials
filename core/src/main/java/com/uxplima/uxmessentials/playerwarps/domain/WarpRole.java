package com.uxplima.uxmessentials.playerwarps.domain;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.jspecify.annotations.Nullable;

public enum WarpRole {
    OWNER,
    CO_OWNER,
    MANAGER;

    private static final Set<WarpCapability> OWNER_CAPS = EnumSet.allOf(WarpCapability.class);
    private static final Set<WarpCapability> CO_OWNER_CAPS = EnumSet.complementOf(EnumSet.of(
            WarpCapability.DELETE, WarpCapability.TRANSFER, WarpCapability.MANAGE_MEMBERS, WarpCapability.SPONSOR));
    private static final Set<WarpCapability> MANAGER_CAPS =
            EnumSet.of(WarpCapability.EDIT_METADATA, WarpCapability.MANAGE_WHITELIST, WarpCapability.MANAGE_BANS);

    public boolean can(WarpCapability capability) {
        Objects.requireNonNull(capability, "capability");
        return switch (this) {
            case OWNER -> OWNER_CAPS.contains(capability);
            case CO_OWNER -> CO_OWNER_CAPS.contains(capability);
            case MANAGER -> MANAGER_CAPS.contains(capability);
        };
    }

    public static Optional<WarpRole> parse(@Nullable String token) {
        if (token == null) {
            return Optional.empty();
        }
        String normalised = token.strip().toUpperCase(Locale.ROOT);
        if (normalised.isEmpty()) {
            return Optional.empty();
        }
        for (WarpRole role : values()) {
            if (role.name().equals(normalised)) {
                return Optional.of(role);
            }
        }
        return Optional.empty();
    }
}
