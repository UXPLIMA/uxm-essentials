package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.util.Objects;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitRefs {

    private BukkitRefs() {}

    public static PlayerRef toRef(Player player) {
        Objects.requireNonNull(player, "player");
        return new PlayerRef(player.getUniqueId(), player.getName());
    }

    public static WorldRef toRef(World world) {
        Objects.requireNonNull(world, "world");
        return new WorldRef(world.getUID(), world.getName());
    }

    public static Position toPosition(Location location) {
        Objects.requireNonNull(location, "location");
        World world = Objects.requireNonNull(location.getWorld(), "location world");
        return new Position(
                toRef(world),
                location.getX(),
                location.getY(),
                location.getZ(),
                location.getYaw(),
                location.getPitch());
    }

    public static Location toLocation(World world, Position position) {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(position, "position");
        return new Location(world, position.x(), position.y(), position.z(), position.yaw(), position.pitch());
    }
}
