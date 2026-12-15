package com.uxplima.uxmessentials.guard.domain.engine;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.uxplima.uxmessentials.guard.domain.ActionId;
import com.uxplima.uxmessentials.guard.domain.ActionTree;
import com.uxplima.uxmessentials.guard.domain.GuardSubject;
import com.uxplima.uxmessentials.guard.domain.Verdict;

public record GuardSnapshot(ActionTree tree, Map<String, WorldIndex> worlds, long generation) {

    public GuardSnapshot {
        worlds = Map.copyOf(worlds);
    }

    public static GuardSnapshot empty(ActionTree tree) {
        return new GuardSnapshot(tree, Map.of(), 0);
    }

    public Optional<WorldIndex> world(String name) {
        return Optional.ofNullable(worlds.get(name));
    }

    public Verdict check(String world, int x, int y, int z, ActionId action, GuardSubject subject) {
        return check(world, x, y, z, tree.indexOf(action), subject);
    }

    public Verdict check(String world, int x, int y, int z, int action, GuardSubject subject) {
        WorldIndex index = worlds.get(world);
        return index == null ? Verdict.UNSET : index.check(x, y, z, action, subject);
    }

    public boolean reachable(String world, int sx, int sy, int sz, int tx, int ty, int tz) {
        WorldIndex index = worlds.get(world);
        return index == null || index.reachable(sx, sy, sz, tx, ty, tz);
    }

    public com.uxplima.uxmessentials.guard.domain.Explanation explain(
            String world, int x, int y, int z, ActionId action, GuardSubject subject) {
        WorldIndex index = worlds.get(world);
        if (index == null) {
            return new com.uxplima.uxmessentials.guard.domain.Explanation(Verdict.UNSET, java.util.List.of(), false);
        }
        return Explainer.explain(tree, index, x, y, z, action, subject);
    }

    public boolean anyWorldSets(int action) {
        for (WorldIndex index : worlds.values()) {
            if (index.locked() || index.sets(action)) {
                return true;
            }
        }
        return false;
    }

    public GuardSnapshot with(WorldIndex index) {
        Map<String, WorldIndex> next = new HashMap<>(worlds);
        next.put(index.world(), index);
        return new GuardSnapshot(tree, next, generation + 1);
    }

    public GuardSnapshot without(String world) {
        Map<String, WorldIndex> next = new HashMap<>(worlds);
        next.remove(world);
        return new GuardSnapshot(tree, next, generation + 1);
    }
}
