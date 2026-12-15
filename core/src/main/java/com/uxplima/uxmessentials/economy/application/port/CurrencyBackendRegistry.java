package com.uxplima.uxmessentials.economy.application.port;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class CurrencyBackendRegistry {

    private final Map<String, CurrencyBackend> byId;

    private CurrencyBackendRegistry(Map<String, CurrencyBackend> byId) {
        this.byId = Collections.unmodifiableMap(new LinkedHashMap<>(byId));
    }

    public static CurrencyBackendRegistry of(Collection<CurrencyBackend> backends) {
        Objects.requireNonNull(backends, "backends");
        Map<String, CurrencyBackend> map = new LinkedHashMap<>();
        for (CurrencyBackend backend : backends) {
            CurrencyBackend previous = map.put(backend.id(), backend);
            if (previous != null) {
                throw new IllegalArgumentException("duplicate currency backend id: " + backend.id());
            }
        }
        return new CurrencyBackendRegistry(map);
    }

    public Optional<CurrencyBackend> find(String id) {
        return Optional.ofNullable(byId.get(Objects.requireNonNull(id, "id")));
    }

    public Set<String> ids() {
        return byId.keySet();
    }
}
