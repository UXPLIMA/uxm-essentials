package com.uxplima.uxmessentials.moderation.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.InvalidNameException;
import com.uxplima.uxmessentials.shared.domain.Position;

public record StoredJail(String name, Position location, Optional<String> server) {

    public static final int MAX_NAME_LENGTH = 64;

    public static final String UNSCOPED = "unscoped";

    public StoredJail {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(server, "server");
        if (server.filter(String::isBlank).isPresent()) {
            throw new IllegalArgumentException("a jail's server must not be blank");
        }
    }

    public static StoredJail of(String rawName, Position location) {
        Objects.requireNonNull(rawName, "rawName");
        Objects.requireNonNull(location, "location");
        return new StoredJail(normalise(rawName), location, Optional.empty());
    }

    public static StoredJail of(String rawName, Position location, String server) {
        Objects.requireNonNull(server, "server");
        return new StoredJail(normalise(rawName), location, Optional.of(server));
    }

    public Optional<String> knownServer() {
        return server.filter(name -> !name.equals(UNSCOPED));
    }

    public boolean livesElsewhere(String localServer) {
        Objects.requireNonNull(localServer, "localServer");
        return knownServer().filter(name -> !name.equals(localServer)).isPresent();
    }

    public static String normalise(String rawName) {
        Objects.requireNonNull(rawName, "rawName");
        String normalised = rawName.strip().toLowerCase(Locale.ROOT);
        if (normalised.isEmpty()) {
            throw new InvalidNameException("jail name must not be blank", MAX_NAME_LENGTH);
        }
        if (normalised.length() > MAX_NAME_LENGTH) {
            throw new InvalidNameException(
                    "jail name must be at most " + MAX_NAME_LENGTH + " characters", MAX_NAME_LENGTH);
        }
        return normalised;
    }
}
