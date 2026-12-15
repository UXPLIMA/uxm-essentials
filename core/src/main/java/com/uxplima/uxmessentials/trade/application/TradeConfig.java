package com.uxplima.uxmessentials.trade.application;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;

public record TradeConfig(
        boolean enabled,
        List<String> currenciesAllowed,
        List<String> itemBlacklist,
        int requestDistance,
        int cooldownSeconds,
        boolean crossServer,
        int requestExpirySeconds,
        boolean audit) {

    private static final List<String> DEFAULT_CURRENCIES = List.of("coins");

    private static final int DEFAULT_COOLDOWN_SECONDS = 5;

    private static final int DEFAULT_REQUEST_EXPIRY_SECONDS = 60;

    public TradeConfig {
        Objects.requireNonNull(currenciesAllowed, "currenciesAllowed");
        Objects.requireNonNull(itemBlacklist, "itemBlacklist");
        currenciesAllowed = List.copyOf(currenciesAllowed);
        itemBlacklist = List.copyOf(itemBlacklist);
        if (cooldownSeconds < 0) {
            throw new IllegalArgumentException("cooldown-seconds must not be negative: " + cooldownSeconds);
        }
        if (requestExpirySeconds < 1) {
            throw new IllegalArgumentException("request-expiry-seconds must be at least 1: " + requestExpirySeconds);
        }
    }

    public static TradeConfig from(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        return new TradeConfig(
                config.getBoolean("enabled", true),
                config.getStringList("currencies-allowed", DEFAULT_CURRENCIES),
                config.getStringList("item-blacklist", List.of()),
                config.getInt("request-distance", 0),
                config.getInt("cooldown-seconds", DEFAULT_COOLDOWN_SECONDS),
                config.getBoolean("cross-server", false),
                config.getInt("request-expiry-seconds", DEFAULT_REQUEST_EXPIRY_SECONDS),
                config.getBoolean("audit", true));
    }

    public boolean hasDistanceLimit() {
        return requestDistance > 0;
    }
}
