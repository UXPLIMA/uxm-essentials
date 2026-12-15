package com.uxplima.uxmessentials.guard.domain;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class Behaviours {

    private static final Behaviours EMPTY = new Behaviours(new EnumMap<>(BehaviourKey.class));

    private final EnumMap<BehaviourKey, String> values;

    private Behaviours(EnumMap<BehaviourKey, String> values) {
        this.values = values;
    }

    public static Behaviours empty() {
        return EMPTY;
    }

    public static Behaviours of(Map<BehaviourKey, String> raw) {
        EnumMap<BehaviourKey, String> copy = new EnumMap<>(BehaviourKey.class);
        raw.forEach((key, value) -> key.normalise(value).ifPresent(v -> copy.put(key, v)));
        return copy.isEmpty() ? EMPTY : new Behaviours(copy);
    }

    public Optional<String> get(BehaviourKey key) {
        return Optional.ofNullable(values.get(key));
    }

    public boolean has(BehaviourKey key) {
        return values.containsKey(key);
    }

    public boolean isEmpty() {
        return values.isEmpty();
    }

    public Behaviours with(BehaviourKey key, String value) {
        String normal = key.normalise(value)
                .orElseThrow(() -> new IllegalArgumentException("invalid value for " + key.key() + ": " + value));
        EnumMap<BehaviourKey, String> copy = new EnumMap<>(BehaviourKey.class);
        copy.putAll(values);
        copy.put(key, normal);
        return new Behaviours(copy);
    }

    public Behaviours without(BehaviourKey key) {
        if (!values.containsKey(key)) {
            return this;
        }
        EnumMap<BehaviourKey, String> copy = new EnumMap<>(values);
        copy.remove(key);
        return copy.isEmpty() ? EMPTY : new Behaviours(copy);
    }

    public Behaviours overlay(Behaviours overrides) {
        if (overrides.isEmpty()) {
            return this;
        }
        if (isEmpty()) {
            return overrides;
        }
        EnumMap<BehaviourKey, String> copy = new EnumMap<>(values);
        copy.putAll(overrides.values);
        return new Behaviours(copy);
    }

    public Map<BehaviourKey, String> asMap() {
        return java.util.Collections.unmodifiableMap(values);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Behaviours other && values.equals(other.values);
    }

    @Override
    public int hashCode() {
        return Objects.hash(values);
    }

    @Override
    public String toString() {
        return values.toString();
    }
}
