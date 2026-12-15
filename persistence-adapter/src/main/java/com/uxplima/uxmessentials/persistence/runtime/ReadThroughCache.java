package com.uxplima.uxmessentials.persistence.runtime;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ReadThroughCache<K, V> {

    private final LoadingCache<K, V> cache;

    private ReadThroughCache(LoadingCache<K, V> cache) {
        this.cache = cache;
    }

    public static <K, V> ReadThroughCache<K, V> create(
            Function<K, V> loader, long maximumSize, Duration expireAfterWrite) {
        Objects.requireNonNull(loader, "loader");
        Objects.requireNonNull(expireAfterWrite, "expireAfterWrite");
        LoadingCache<K, V> cache = Caffeine.newBuilder()
                .maximumSize(maximumSize)
                .expireAfterWrite(expireAfterWrite)
                .build(loader::apply);
        return new ReadThroughCache<>(cache);
    }

    public V get(K key) {
        return cache.get(Objects.requireNonNull(key, "key"));
    }

    public Optional<V> getIfPresent(K key) {
        return Optional.ofNullable(cache.getIfPresent(Objects.requireNonNull(key, "key")));
    }

    public boolean replace(K key, V expected, V fresh) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(expected, "expected");
        Objects.requireNonNull(fresh, "fresh");
        return cache.asMap().replace(key, expected, fresh);
    }

    public void invalidate(K key) {
        cache.invalidate(Objects.requireNonNull(key, "key"));
    }

    public void invalidateAll() {
        cache.invalidateAll();
    }
}
