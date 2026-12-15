package com.uxplima.uxmessentials.teleport.adapter;

import java.util.Objects;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TeleportRefs {

    private TeleportRefs() {}

    public static Position positionOf(Player player) {
        return BukkitRefs.toPosition(location(player));
    }

    public static Location location(Player player) {
        Objects.requireNonNull(player, "player");
        return Objects.requireNonNull(player.getLocation(), "player location");
    }
}
