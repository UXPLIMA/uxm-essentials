package com.uxplima.uxmessentials.worlds.adapter.inbound.gui;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.worlds.domain.BuiltInGenerators;
import com.uxplima.uxmessentials.worlds.domain.GeneratorRef;
import com.uxplima.uxmessentials.worlds.domain.WorldCreateOptions;
import com.uxplima.uxmessentials.worlds.domain.WorldDefaults;
import com.uxplima.uxmessentials.worlds.domain.WorldEnvironment;
import com.uxplima.uxmessentials.worlds.domain.WorldGenType;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record WorldCreateDraft(
        String name,
        WorldEnvironment environment,
        WorldGenType worldType,
        @Nullable String generator,
        Optional<Long> seed) {

    public WorldCreateDraft {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(environment, "environment");
        Objects.requireNonNull(worldType, "worldType");
        Objects.requireNonNull(seed, "seed");
    }

    public static WorldCreateDraft from(WorldDefaults defaults) {
        Objects.requireNonNull(defaults, "defaults");
        return new WorldCreateDraft("", defaults.environment(), defaults.worldType(), null, Optional.empty());
    }

    public WorldCreateDraft withName(String value) {
        return new WorldCreateDraft(value, environment, worldType, generator, seed);
    }

    public WorldCreateDraft withEnvironment(WorldEnvironment value) {
        return new WorldCreateDraft(name, value, worldType, generator, seed);
    }

    public WorldCreateDraft withWorldType(WorldGenType value) {
        return new WorldCreateDraft(name, environment, value, generator, seed);
    }

    public WorldCreateDraft withGenerator(@Nullable String value) {
        return new WorldCreateDraft(name, environment, worldType, value, seed);
    }

    public WorldCreateDraft withSeed(Optional<Long> value) {
        return new WorldCreateDraft(name, environment, worldType, generator, value);
    }

    public Optional<String> generatorId() {
        return Optional.ofNullable(generator);
    }

    public boolean hasName() {
        return !name.isBlank();
    }

    public WorldCreateOptions toOptions() {
        Optional<GeneratorRef> generatorRef = generatorId().map(BuiltInGenerators::ref);
        return new WorldCreateOptions(Optional.of(environment), Optional.of(worldType), seed, generatorRef);
    }
}
