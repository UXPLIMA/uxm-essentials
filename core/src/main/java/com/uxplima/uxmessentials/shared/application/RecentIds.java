package com.uxplima.uxmessentials.shared.application;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class RecentIds {

    private static final int CAPACITY = 4096;

    private final Map<UUID, Boolean> seen = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, Boolean> eldest) {
            return size() > CAPACITY;
        }
    };

    public synchronized boolean firstTime(UUID id) {
        Objects.requireNonNull(id, "id");
        return seen.put(id, Boolean.TRUE) == null;
    }
}
