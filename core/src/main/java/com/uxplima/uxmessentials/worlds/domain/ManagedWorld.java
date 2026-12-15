package com.uxplima.uxmessentials.worlds.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record ManagedWorld(
        WorldName name,
        WorldSpec spec,
        Optional<String> alias,
        boolean autoLoad,
        boolean adopted,
        Optional<UUID> knownUid,
        Instant createdAt,
        Optional<UUID> createdBy,
        WorldSettings settings) {

    public ManagedWorld {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(alias, "alias");
        Objects.requireNonNull(knownUid, "knownUid");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(createdBy, "createdBy");
        Objects.requireNonNull(settings, "settings");
    }

    public static ManagedWorld created(
            WorldName name, WorldSpec spec, boolean autoLoad, Optional<UUID> creator, Instant createdAt) {
        return new ManagedWorld(
                name,
                spec,
                Optional.empty(),
                autoLoad,
                false,
                Optional.empty(),
                createdAt,
                creator,
                WorldSettings.defaults());
    }

    public static ManagedWorld adopted(WorldName name, WorldSpec spec, UUID uid, Instant createdAt) {
        return new ManagedWorld(
                name,
                spec,
                Optional.empty(),
                true,
                true,
                Optional.of(Objects.requireNonNull(uid, "uid")),
                createdAt,
                Optional.empty(),
                WorldSettings.defaults());
    }

    public ManagedWorld withAlias(Optional<String> newAlias) {
        return new ManagedWorld(name, spec, newAlias, autoLoad, adopted, knownUid, createdAt, createdBy, settings);
    }

    public ManagedWorld withAutoLoad(boolean newAutoLoad) {
        return new ManagedWorld(name, spec, alias, newAutoLoad, adopted, knownUid, createdAt, createdBy, settings);
    }

    public ManagedWorld withKnownUid(UUID uid) {
        return new ManagedWorld(
                name,
                spec,
                alias,
                autoLoad,
                adopted,
                Optional.of(Objects.requireNonNull(uid, "uid")),
                createdAt,
                createdBy,
                settings);
    }

    public ManagedWorld withSettings(WorldSettings newSettings) {
        return new ManagedWorld(
                name,
                spec,
                alias,
                autoLoad,
                adopted,
                knownUid,
                createdAt,
                createdBy,
                Objects.requireNonNull(newSettings, "settings"));
    }
}
