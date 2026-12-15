package com.uxplima.uxmessentials.shared.application.port;

import java.util.List;
import java.util.Objects;

public interface ConfigStore {

    boolean getBoolean(String path, boolean fallback);

    String getString(String path, String fallback);

    int getInt(String path, int fallback);

    default long getLong(String path, long fallback) {
        long probe = fallback == Long.MIN_VALUE ? Long.MAX_VALUE : Long.MIN_VALUE;
        long read = getInt(path, (int) probe);
        return read == (int) probe ? fallback : read;
    }

    default double getDouble(String path, double fallback) {
        String raw = getString(path, "");
        if (raw.isEmpty()) {
            return fallback;
        }
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    default List<String> getStringList(String path, List<String> fallback) {
        Objects.requireNonNull(fallback, "fallback");
        return List.copyOf(fallback);
    }

    default void reload() {}

    default boolean isScoped() {
        return false;
    }

    default ConfigStore scoped(String prefix) {
        Objects.requireNonNull(prefix, "prefix");
        if (prefix.isEmpty()) {
            return this;
        }
        return new ScopedConfigStore(this, prefix);
    }

    default int getListSize(String path) {
        return 0;
    }

    default List<String> getKeys(String path) {
        return List.of();
    }
}
