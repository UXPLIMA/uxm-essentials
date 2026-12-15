package com.uxplima.uxmessentials.security.adapter;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class FreezeTeleports {

    private final Set<UUID> allowed = ConcurrentHashMap.newKeySet();

    public boolean teleport(Player player, Location destination) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(destination, "destination");
        UUID id = player.getUniqueId();
        allowed.add(id);
        try {
            var ignored = player.teleportAsync(destination).whenComplete((moved, failure) -> allowed.remove(id));
            return true;
        } catch (RuntimeException refused) {
            allowed.remove(id);
            return false;
        }
    }

    public boolean consume(UUID playerId) {
        return allowed.remove(Objects.requireNonNull(playerId, "playerId"));
    }

    public void clearAll() {
        allowed.clear();
    }
}
