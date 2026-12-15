package com.uxplima.uxmessentials.vote.domain.reward;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public record RewardSpec(
        int chancePercent,
        Optional<String> requiredPermission,
        List<String> commands,
        List<String> messages,
        List<String> broadcasts,
        List<ItemReward> items,
        Set<String> worlds) {

    public RewardSpec {
        Objects.requireNonNull(requiredPermission, "requiredPermission");
        Objects.requireNonNull(commands, "commands");
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(broadcasts, "broadcasts");
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(worlds, "worlds");
        if (chancePercent < 0 || chancePercent > 100) {
            throw new IllegalArgumentException("chancePercent must be in 0..100: " + chancePercent);
        }
        commands = List.copyOf(commands);
        messages = List.copyOf(messages);
        broadcasts = List.copyOf(broadcasts);
        items = List.copyOf(items);
        worlds = Set.copyOf(worlds);
    }

    public boolean appliesInWorld(String worldName) {
        Objects.requireNonNull(worldName, "worldName");
        return worlds.isEmpty() || worlds.contains(worldName);
    }
}
