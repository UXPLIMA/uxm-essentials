package com.uxplima.uxmessentials.holograms.adapter.outbound;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HologramPageState {

    private final Map<String, Map<UUID, Integer>> pages = new ConcurrentHashMap<>();

    int currentPage(String name, UUID viewer, int pageCount) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(viewer, "viewer");
        if (pageCount <= 1) {
            return 0;
        }
        Integer page = pages.getOrDefault(name, Map.of()).get(viewer);
        return page == null ? 0 : Math.floorMod(page, pageCount);
    }

    int advance(String name, UUID viewer, int pageCount) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(viewer, "viewer");
        if (pageCount <= 1) {
            return 0;
        }
        Map<UUID, Integer> byViewer = pages.computeIfAbsent(name, key -> new ConcurrentHashMap<>());
        return byViewer.compute(
                viewer, (key, current) -> Math.floorMod((current == null ? 0 : current) + 1, pageCount));
    }

    void clear(String name) {
        pages.remove(Objects.requireNonNull(name, "name"));
    }

    void clearAll() {
        pages.clear();
    }
}
