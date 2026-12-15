package com.uxplima.uxmessentials.shared.adapter.outbound.api;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class QueryContexts {

    private final Map<Class<?>, Object> surfaces = new ConcurrentHashMap<>();

    public static QueryContexts empty() {
        return new QueryContexts();
    }

    public <T> QueryContexts register(Class<T> type, T surface) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(surface, "surface");
        Object previous = surfaces.putIfAbsent(type, surface);
        if (previous != null) {
            throw new IllegalStateException("query surface already registered: " + type.getName());
        }
        return this;
    }

    public <T> Optional<T> find(Class<T> type) {
        Objects.requireNonNull(type, "type");
        return Optional.ofNullable(type.cast(surfaces.get(type)));
    }
}
