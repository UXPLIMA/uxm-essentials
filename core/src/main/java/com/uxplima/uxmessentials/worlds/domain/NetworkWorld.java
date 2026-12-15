package com.uxplima.uxmessentials.worlds.domain;

import java.util.Objects;
import java.util.Optional;

public record NetworkWorld(String server, ManagedWorld world) {

    public static final String UNSCOPED = "unscoped";

    public NetworkWorld {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(world, "world");
    }

    public Optional<String> knownServer() {
        return unclaimed() ? Optional.empty() : Optional.of(server);
    }

    public boolean unclaimed() {
        return server.isBlank() || server.equals(UNSCOPED);
    }

    public boolean livesOn(String localScope) {
        Objects.requireNonNull(localScope, "localScope");
        return server.equals(localScope);
    }

    public WorldName name() {
        return world.name();
    }
}
