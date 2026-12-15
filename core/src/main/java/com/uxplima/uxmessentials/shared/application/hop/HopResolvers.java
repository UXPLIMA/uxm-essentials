package com.uxplima.uxmessentials.shared.application.hop;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class HopResolvers {

    private final Map<HopKind, HopResolver> byKind = new ConcurrentHashMap<>();

    public void register(HopResolver resolver) {
        Objects.requireNonNull(resolver, "resolver");
        if (resolver.kind() == HopKind.UNKNOWN) {
            throw new IllegalArgumentException("no resolver may serve the unknown kind");
        }
        HopResolver earlier = byKind.putIfAbsent(resolver.kind(), resolver);
        if (earlier != null && earlier != resolver) {
            throw new IllegalStateException("a resolver for " + resolver.kind() + " is already registered");
        }
    }

    public Optional<HopResolver> find(HopKind kind) {
        Objects.requireNonNull(kind, "kind");
        return Optional.ofNullable(byKind.get(kind));
    }

    public boolean isEmpty() {
        return byKind.isEmpty();
    }
}
