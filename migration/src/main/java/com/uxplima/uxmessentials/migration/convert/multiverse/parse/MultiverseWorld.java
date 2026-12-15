package com.uxplima.uxmessentials.migration.convert.multiverse.parse;

import java.util.Objects;
import java.util.Optional;

public record MultiverseWorld(
        String name,
        Optional<String> alias,
        Optional<String> environment,
        Optional<Long> seed,
        Optional<String> generator,
        Optional<String> difficulty,
        Optional<Boolean> pvp,
        Optional<Boolean> autoLoad,
        Optional<Integer> playerLimit,
        Optional<String> gameMode,
        Optional<Double> entryFee,
        Optional<MultiverseSpawn> spawn) {

    public MultiverseWorld {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(alias, "alias");
        Objects.requireNonNull(environment, "environment");
        Objects.requireNonNull(seed, "seed");
        Objects.requireNonNull(generator, "generator");
        Objects.requireNonNull(difficulty, "difficulty");
        Objects.requireNonNull(pvp, "pvp");
        Objects.requireNonNull(autoLoad, "autoLoad");
        Objects.requireNonNull(playerLimit, "playerLimit");
        Objects.requireNonNull(gameMode, "gameMode");
        Objects.requireNonNull(entryFee, "entryFee");
        Objects.requireNonNull(spawn, "spawn");
    }
}
