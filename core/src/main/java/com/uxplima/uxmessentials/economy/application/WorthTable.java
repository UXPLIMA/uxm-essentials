package com.uxplima.uxmessentials.economy.application;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class WorthTable implements WorthSource {

    private final Map<String, Worth> prices;

    public WorthTable(Map<String, Worth> prices) {
        Objects.requireNonNull(prices, "prices");
        Map<String, Worth> normalized = new HashMap<>();
        prices.forEach((material, worth) -> normalized.put(
                Objects.requireNonNull(material, "material").toLowerCase(Locale.ROOT),
                Objects.requireNonNull(worth, "worth")));
        this.prices = Map.copyOf(normalized);
    }

    public static WorthTable empty() {
        return new WorthTable(Map.of());
    }

    @Override
    public Optional<Worth> unitPrice(String material) {
        Objects.requireNonNull(material, "material");
        return Optional.ofNullable(prices.get(material.toLowerCase(Locale.ROOT)));
    }
}
