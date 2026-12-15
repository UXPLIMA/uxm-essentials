package com.uxplima.uxmessentials.survival.domain;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

public final class ConnectedBlockSearch {

    private final int maxBlocks;

    public ConnectedBlockSearch(int maxBlocks) {
        if (maxBlocks < 1) {
            throw new IllegalArgumentException("maxBlocks must be at least 1: " + maxBlocks);
        }
        this.maxBlocks = maxBlocks;
    }

    public List<BlockPos> from(BlockPos origin, Predicate<BlockPos> matches) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(matches, "matches");
        List<BlockPos> visited = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> frontier = new ArrayDeque<>();
        visited.add(origin);
        seen.add(origin);
        frontier.add(origin);
        while (!frontier.isEmpty() && visited.size() < maxBlocks) {
            expand(frontier.poll(), matches, visited, seen, frontier);
        }
        return List.copyOf(visited);
    }

    private void expand(
            BlockPos current,
            Predicate<BlockPos> matches,
            List<BlockPos> visited,
            Set<BlockPos> seen,
            Deque<BlockPos> frontier) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    if (visited.size() >= maxBlocks) {
                        return;
                    }
                    BlockPos neighbour = current.offset(dx, dy, dz);
                    if (seen.add(neighbour) && matches.test(neighbour)) {
                        visited.add(neighbour);
                        frontier.add(neighbour);
                    }
                }
            }
        }
    }
}
