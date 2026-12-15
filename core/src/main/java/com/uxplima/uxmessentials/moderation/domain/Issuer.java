package com.uxplima.uxmessentials.moderation.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record Issuer(Optional<UUID> uuid, String name) {

    public Issuer {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("issuer name must not be blank");
        }
    }

    public static Issuer console(String name) {
        return new Issuer(Optional.empty(), name);
    }

    public static Issuer of(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return new Issuer(Optional.of(who.uuid()), who.name());
    }

    public static Issuer stored(Optional<UUID> uuid, String name) {
        return new Issuer(uuid, name);
    }
}
