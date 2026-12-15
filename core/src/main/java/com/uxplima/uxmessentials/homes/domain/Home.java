package com.uxplima.uxmessentials.homes.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public record Home(
        PlayerRef owner,
        HomeSlot slot,
        Position location,
        Optional<HomeLabel> label,
        Optional<HomeIcon> icon,
        boolean isPublic,
        Instant createdAt,
        Instant updatedAt,
        Optional<String> server) {

    public static final String UNSCOPED = "unscoped";

    public Home {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(slot, "slot");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        Objects.requireNonNull(server, "server");
        if (server.filter(String::isBlank).isPresent()) {
            throw new IllegalArgumentException("a home's server must not be blank");
        }
    }

    public static Home create(PlayerRef owner, HomeSlot slot, Position location, Instant now) {
        Objects.requireNonNull(now, "now");
        return new Home(owner, slot, location, Optional.empty(), Optional.empty(), false, now, now, Optional.empty());
    }

    public static Home create(PlayerRef owner, HomeSlot slot, Position location, String onServer, Instant now) {
        return create(owner, slot, location, now).onServer(onServer);
    }

    public Home relocatedTo(Position newLocation, Optional<String> onServer, Instant now) {
        Objects.requireNonNull(newLocation, "newLocation");
        Objects.requireNonNull(onServer, "onServer");
        Objects.requireNonNull(now, "now");
        Optional<String> server = onServer.isPresent() ? onServer : Optional.of(UNSCOPED);
        return new Home(owner, slot, newLocation, label, icon, isPublic, createdAt, now, server);
    }

    public Home onServer(String onServer) {
        Objects.requireNonNull(onServer, "onServer");
        return new Home(owner, slot, location, label, icon, isPublic, createdAt, updatedAt, Optional.of(onServer));
    }

    public Optional<String> knownServer() {
        return server.filter(name -> !name.equals(UNSCOPED));
    }

    public boolean livesElsewhere(String localServer) {
        Objects.requireNonNull(localServer, "localServer");
        return knownServer().filter(name -> !name.equals(localServer)).isPresent();
    }

    public Home withLabel(Optional<HomeLabel> newLabel, Instant now) {
        Objects.requireNonNull(newLabel, "newLabel");
        Objects.requireNonNull(now, "now");
        return new Home(owner, slot, location, newLabel, icon, isPublic, createdAt, now, server);
    }

    public Home withIcon(Optional<HomeIcon> newIcon, Instant now) {
        Objects.requireNonNull(newIcon, "newIcon");
        Objects.requireNonNull(now, "now");
        return new Home(owner, slot, location, label, newIcon, isPublic, createdAt, now, server);
    }

    public Home withVisibility(boolean makePublic, Instant now) {
        Objects.requireNonNull(now, "now");
        return new Home(owner, slot, location, label, icon, makePublic, createdAt, now, server);
    }
}
