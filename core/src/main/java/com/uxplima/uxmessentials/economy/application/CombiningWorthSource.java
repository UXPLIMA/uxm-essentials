package com.uxplima.uxmessentials.economy.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.application.port.WorthOverrideStore;

public final class CombiningWorthSource implements WorthSource {

    private final WorthOverrideStore overrides;
    private final WorthTable config;
    private final WorthSource fallback;

    public CombiningWorthSource(WorthOverrideStore overrides, WorthTable config) {
        this(overrides, config, material -> Optional.empty());
    }

    public CombiningWorthSource(WorthOverrideStore overrides, WorthTable config, WorthSource fallback) {
        this.overrides = Objects.requireNonNull(overrides, "overrides");
        this.config = Objects.requireNonNull(config, "config");
        this.fallback = Objects.requireNonNull(fallback, "fallback");
    }

    @Override
    public Optional<Worth> unitPrice(String material) {
        Objects.requireNonNull(material, "material");
        return overrides.find(material).or(() -> config.unitPrice(material)).or(() -> fallback.unitPrice(material));
    }
}
