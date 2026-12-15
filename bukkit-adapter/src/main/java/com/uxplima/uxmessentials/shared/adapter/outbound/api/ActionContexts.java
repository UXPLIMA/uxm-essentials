package com.uxplima.uxmessentials.shared.adapter.outbound.api;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ActionContexts {

    private final Map<Class<?>, Function<String, ?>> surfaces = new ConcurrentHashMap<>();

    public static ActionContexts empty() {
        return new ActionContexts();
    }

    public <T> ActionContexts register(Class<T> type, Function<String, T> factory) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(factory, "factory");
        Function<String, ?> previous = surfaces.putIfAbsent(type, factory);
        if (previous != null) {
            throw new IllegalStateException("action surface already registered: " + type.getName());
        }
        return this;
    }

    public <T> Optional<T> find(Class<T> type, String source) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(source, "source");
        Function<String, ?> factory = surfaces.get(type);
        return factory == null ? Optional.empty() : Optional.of(type.cast(factory.apply(source)));
    }
}
