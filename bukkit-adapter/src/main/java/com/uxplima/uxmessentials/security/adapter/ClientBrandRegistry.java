package com.uxplima.uxmessentials.security.adapter;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ClientBrandRegistry {

    private final ConcurrentHashMap<UUID, String> brands = new ConcurrentHashMap<>();

    public void record(UUID playerId, String brand) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(brand, "brand");
        brands.put(playerId, brand);
    }

    public Optional<String> brandOf(UUID playerId) {
        return Optional.ofNullable(brands.get(Objects.requireNonNull(playerId, "playerId")));
    }

    public void clear(UUID playerId) {
        brands.remove(Objects.requireNonNull(playerId, "playerId"));
    }

    public void clearAll() {
        brands.clear();
    }
}
