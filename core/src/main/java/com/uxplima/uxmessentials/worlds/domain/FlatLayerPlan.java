package com.uxplima.uxmessentials.worlds.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record FlatLayerPlan(List<FlatLayer> layers) {

    public FlatLayerPlan {
        Objects.requireNonNull(layers, "layers");
        layers = List.copyOf(layers);
    }

    public int total() {
        return layers.stream().mapToInt(FlatLayer::height).sum();
    }

    public static FlatLayerPlan defaults() {
        return new FlatLayerPlan(List.of(
                new FlatLayer(BlockId.of("minecraft:bedrock"), 1),
                new FlatLayer(BlockId.of("minecraft:dirt"), 3),
                new FlatLayer(BlockId.of("minecraft:grass_block"), 1)));
    }

    public static FlatLayerPlan parse(List<String> raw) {
        Objects.requireNonNull(raw, "raw");
        List<FlatLayer> parsed = raw.stream()
                .map(FlatLayerPlan::parseLayer)
                .flatMap(Optional::stream)
                .toList();
        return parsed.isEmpty() ? defaults() : new FlatLayerPlan(parsed);
    }

    private static Optional<FlatLayer> parseLayer(String entry) {
        if (entry == null) {
            return Optional.empty();
        }
        String[] parts = entry.trim().split(" ", -1);
        if (parts.length != 2) {
            return Optional.empty();
        }
        try {
            int height = Integer.parseInt(parts[1].trim());
            if (height < 1) {
                return Optional.empty();
            }
            return Optional.of(new FlatLayer(BlockId.of(parts[0]), height));
        } catch (IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }
}
