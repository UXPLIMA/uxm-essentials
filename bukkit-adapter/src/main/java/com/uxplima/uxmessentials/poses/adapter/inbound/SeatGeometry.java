package com.uxplima.uxmessentials.poses.adapter.inbound;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;

import com.uxplima.uxmessentials.poses.domain.SittableBlocks;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.domain.Position;

public final class SeatGeometry {

    private SeatGeometry() {}

    public record SeatTarget(Position position, float yaw) {
        public SeatTarget {
            Objects.requireNonNull(position, "position");
        }
    }

    public static Optional<SeatTarget> forBlock(Block block, SittableBlocks policy, float fallbackYaw) {
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(policy, "policy");
        String material = block.getType().name();
        if (!policy.isSittable(material)) {
            return Optional.empty();
        }
        float yaw = policy.facingApplies(material) ? facingYaw(block, fallbackYaw) : fallbackYaw;
        Location base = block.getLocation();
        Position seat = new Position(
                BukkitRefs.toRef(block.getWorld()),
                base.getBlockX() + 0.5,
                base.getBlockY() + policy.seatOffset(material),
                base.getBlockZ() + 0.5,
                yaw,
                0f);
        return Optional.of(new SeatTarget(seat, yaw));
    }

    private static float facingYaw(Block block, float fallbackYaw) {
        BlockData data = block.getBlockData();
        return data instanceof Directional directional ? yawOf(directional.getFacing()) : fallbackYaw;
    }

    private static float yawOf(BlockFace face) {
        return switch (face) {
            case WEST -> 90f;
            case NORTH -> 180f;
            case EAST -> -90f;
            default -> 0f;
        };
    }
}
