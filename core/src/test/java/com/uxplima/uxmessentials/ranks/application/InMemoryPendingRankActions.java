package com.uxplima.uxmessentials.ranks.application;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.uxplima.uxmessentials.ranks.application.port.PendingRankActions;

final class InMemoryPendingRankActions implements PendingRankActions {

    private final Map<UUID, List<String>> kept = new HashMap<>();
    private boolean failing;

    @Override
    public void keep(UUID player, List<String> lines) {
        if (failing) {
            throw new IllegalStateException("database down");
        }
        kept.computeIfAbsent(player, id -> new ArrayList<>()).addAll(lines);
    }

    @Override
    public List<String> take(UUID player) {
        if (failing) {
            throw new IllegalStateException("database down");
        }
        List<String> lines = kept.remove(player);
        return lines == null ? List.of() : List.copyOf(lines);
    }

    List<String> keptFor(UUID player) {
        return List.copyOf(kept.getOrDefault(player, List.of()));
    }

    void fail() {
        failing = true;
    }
}
