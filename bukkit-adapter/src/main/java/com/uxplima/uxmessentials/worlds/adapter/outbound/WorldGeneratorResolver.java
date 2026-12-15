package com.uxplima.uxmessentials.worlds.adapter.outbound;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.generator.ChunkGenerator;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.worlds.domain.BiomeId;
import com.uxplima.uxmessentials.worlds.domain.BuiltInGenerators;
import com.uxplima.uxmessentials.worlds.domain.FlatLayerPlan;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorldGeneratorResolver {

    private final ChunkGenerator voidGen;
    private final ChunkGenerator flatGen;

    public WorldGeneratorResolver(FlatLayerPlan flatPlan, BiomeId voidBiome, BiomeId flatBiome, Logger log) {
        Objects.requireNonNull(flatPlan, "flatPlan");
        Objects.requireNonNull(voidBiome, "voidBiome");
        Objects.requireNonNull(flatBiome, "flatBiome");
        Objects.requireNonNull(log, "log");
        this.voidGen = new VoidChunkGenerator(ConstantBiomeProvider.from(voidBiome, log));
        this.flatGen = FlatChunkGenerator.from(flatPlan, ConstantBiomeProvider.from(flatBiome, log), log);
    }

    public Optional<ChunkGenerator> resolve(String id) {
        Objects.requireNonNull(id, "id");
        return switch (id.toLowerCase(Locale.ROOT)) {
            case BuiltInGenerators.VOID -> Optional.of(voidGen);
            case BuiltInGenerators.FLAT -> Optional.of(flatGen);
            default -> Optional.empty();
        };
    }
}
