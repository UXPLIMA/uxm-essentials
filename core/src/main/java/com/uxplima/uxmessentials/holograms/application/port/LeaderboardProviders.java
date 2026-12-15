package com.uxplima.uxmessentials.holograms.application.port;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LeaderboardProviders {

    private final Map<String, LeaderboardProvider> byId;

    public LeaderboardProviders(Map<String, LeaderboardProvider> byId) {
        Objects.requireNonNull(byId, "byId");
        Map<String, LeaderboardProvider> copy = new LinkedHashMap<>();
        byId.forEach((id, provider) -> copy.put(
                Objects.requireNonNull(id, "id").toLowerCase(Locale.ROOT), Objects.requireNonNull(provider, id)));
        this.byId = Collections.unmodifiableMap(copy);
    }

    public Optional<LeaderboardProvider> find(String id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(byId.get(id.toLowerCase(Locale.ROOT)));
    }

    public Set<String> ids() {
        return byId.keySet();
    }
}
