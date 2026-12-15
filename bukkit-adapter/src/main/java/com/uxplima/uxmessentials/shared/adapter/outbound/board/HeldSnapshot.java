package com.uxplima.uxmessentials.shared.adapter.outbound.board;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.uxmlib.board.Ranked;
import com.uxplima.uxmlib.board.Snapshot;

final class HeldSnapshot implements Snapshot {

    private final Supplier<Map<UUID, Long>> source;
    private volatile Map<UUID, Long> held = Map.of();

    HeldSnapshot(Supplier<Map<UUID, Long>> source) {
        this.source = Objects.requireNonNull(source, "source");
    }

    @Override
    public List<Ranked> top(int limit) {
        held = Map.copyOf(source.get());
        return held.entrySet().stream()
                .filter(entry -> entry.getValue() > 0)
                .sorted(Map.Entry.<UUID, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(limit)
                .map(entry -> new Ranked(entry.getKey(), null, entry.getValue()))
                .toList();
    }

    @Override
    public Map<Long, Integer> countByScore() {
        Map<Long, Integer> counted = new HashMap<>();
        held.values().stream().filter(score -> score > 0).forEach(score -> counted.merge(score, 1, Integer::sum));
        return Map.copyOf(counted);
    }

    @Override
    public OptionalLong scoreOf(UUID player) {
        Long score = held.get(player);
        return score == null ? OptionalLong.empty() : OptionalLong.of(score);
    }

    void set(UUID player, long score) {
        Map<UUID, Long> next = new HashMap<>(held);
        next.put(player, score);
        held = Map.copyOf(next);
    }
}
