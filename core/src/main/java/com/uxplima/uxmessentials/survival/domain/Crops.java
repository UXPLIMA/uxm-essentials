package com.uxplima.uxmessentials.survival.domain;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class Crops {

    private static final Map<String, String> CROP_TO_SEED = Map.of(
            "WHEAT", "WHEAT_SEEDS",
            "CARROTS", "CARROT",
            "POTATOES", "POTATO",
            "BEETROOTS", "BEETROOT_SEEDS",
            "NETHER_WART", "NETHER_WART");

    private Crops() {}

    public static Optional<String> seedFor(String crop) {
        Objects.requireNonNull(crop, "crop");
        return Optional.ofNullable(CROP_TO_SEED.get(crop));
    }
}
