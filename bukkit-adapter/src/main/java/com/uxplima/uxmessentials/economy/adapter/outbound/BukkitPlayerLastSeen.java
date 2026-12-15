package com.uxplima.uxmessentials.economy.adapter.outbound;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Bukkit;

import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitPlayerLastSeen implements EconomyMaintenanceTask.PlayerLastSeen {

    private final PlayerLookup players;

    public BukkitPlayerLastSeen(PlayerLookup players) {
        this.players = Objects.requireNonNull(players, "players");
    }

    @Override
    public long lastSeenMillis(UUID uuid) {
        if (players.isOnline(uuid)) {
            return System.currentTimeMillis();
        }
        return Bukkit.getOfflinePlayer(uuid).getLastSeen();
    }
}
