package com.uxplima.uxmessentials.persistence.runtime;

import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record SnapshotSwap<V>(Map<String, V> before, Map<String, V> after) {

    public SnapshotSwap {
        Objects.requireNonNull(before, "before");
        Objects.requireNonNull(after, "after");
    }

    public static <V> Optional<SnapshotSwap<V>> reload(
            AtomicReference<Map<String, V>> ref, Supplier<Map<String, V>> load) {
        Objects.requireNonNull(ref, "ref");
        Objects.requireNonNull(load, "load");
        for (int attempt = 0; attempt < 2; attempt++) {
            Map<String, V> current = ref.get();
            Map<String, V> fresh = load.get();
            if (current == null) {
                ref.compareAndSet(null, fresh);
                return Optional.empty();
            }
            if (ref.compareAndSet(current, fresh)) {
                return Optional.of(new SnapshotSwap<>(current, fresh));
            }
        }
        return Optional.empty();
    }

    public Set<String> changedKeys() {
        Set<String> changed = new HashSet<>();
        after.forEach((key, value) -> {
            if (!value.equals(before.get(key))) {
                changed.add(key);
            }
        });
        for (String key : before.keySet()) {
            if (!after.containsKey(key)) {
                changed.add(key);
            }
        }
        return changed;
    }
}
