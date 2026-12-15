package com.uxplima.uxmessentials.api.view;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record UxmIssuer(Optional<UUID> uuid, String name) {

    public UxmIssuer {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(name, "name");
    }

    public boolean isConsole() {
        return uuid.isEmpty();
    }
}
