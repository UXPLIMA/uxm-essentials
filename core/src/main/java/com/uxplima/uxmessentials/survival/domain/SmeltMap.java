package com.uxplima.uxmessentials.survival.domain;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record SmeltMap(Map<String, String> mapping) {

    public SmeltMap {
        Objects.requireNonNull(mapping, "mapping");
        Map<String, String> normalised = new LinkedHashMap<>();
        mapping.forEach((raw, smelted) -> {
            Objects.requireNonNull(raw, "raw material");
            Objects.requireNonNull(smelted, "smelted material");
            normalised.put(raw.toUpperCase(Locale.ROOT), smelted.toUpperCase(Locale.ROOT));
        });
        mapping = Map.copyOf(normalised);
    }

    public Optional<String> smelted(String dropMaterial) {
        Objects.requireNonNull(dropMaterial, "dropMaterial");
        return Optional.ofNullable(mapping.get(dropMaterial.toUpperCase(Locale.ROOT)));
    }

    public boolean isEmpty() {
        return mapping.isEmpty();
    }
}
