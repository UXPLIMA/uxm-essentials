package com.uxplima.uxmessentials.vanish.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record StoredVanish(
        boolean vanished,
        Optional<VanishLevel> level,
        Optional<String> server,
        Instant updatedAt,
        Optional<Instant> seenAt,
        Optional<Instant> departedAt) {

    public StoredVanish {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(updatedAt, "updatedAt");
        Objects.requireNonNull(seenAt, "seenAt");
        Objects.requireNonNull(departedAt, "departedAt");
        if (!vanished && (level.isPresent() || server.isPresent() || seenAt.isPresent() || departedAt.isPresent())) {
            throw new IllegalArgumentException("a visible player has no vanish level, server, sighting or departure");
        }
    }

    public static StoredVanish vanished(VanishLevel level, String server, Instant at) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(server, "server");
        return new StoredVanish(true, Optional.of(level), Optional.of(server), at, Optional.of(at), Optional.empty());
    }

    public static StoredVanish visible(Instant at) {
        return new StoredVanish(false, Optional.empty(), Optional.empty(), at, Optional.empty(), Optional.empty());
    }

    public StoredVanish departed(Instant at) {
        Objects.requireNonNull(at, "at");
        if (!vanished) {
            throw new IllegalStateException("only a vanished player's departure is kept");
        }
        return new StoredVanish(true, level, server, updatedAt, seenAt, Optional.of(at));
    }

    public StoredVanish seenOn(String onServer, Instant at) {
        Objects.requireNonNull(onServer, "onServer");
        Objects.requireNonNull(at, "at");
        if (!vanished) {
            throw new IllegalStateException("only a vanished player is seen on a server");
        }
        return new StoredVanish(true, level, Optional.of(onServer), updatedAt, Optional.of(at), Optional.empty());
    }

    public VanishLevel levelOrDefault() {
        return level.orElse(VanishLevel.DEFAULT);
    }

    public boolean seenWithin(Instant now, Duration window) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(window, "window");
        return seenAt.map(seen -> !now.isAfter(seen.plus(window))).orElse(false);
    }

    public boolean restores(boolean persist, boolean switching, Instant now, Duration hopWindow) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(hopWindow, "hopWindow");
        if (!vanished) {
            return false;
        }
        if (persist) {
            return true;
        }
        return departedAt.map(left -> !now.isAfter(left.plus(hopWindow))).orElse(switching);
    }
}
