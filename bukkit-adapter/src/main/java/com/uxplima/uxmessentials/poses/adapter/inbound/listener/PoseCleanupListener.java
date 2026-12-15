package com.uxplima.uxmessentials.poses.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.WorldUnloadEvent;

import com.uxplima.uxmessentials.poses.adapter.outbound.BukkitPacketPosePort;
import com.uxplima.uxmessentials.poses.adapter.outbound.BukkitSeatPort;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PoseCleanupListener implements Listener {

    private final BukkitSeatPort seats;
    private final BukkitPacketPosePort poses;

    public PoseCleanupListener(BukkitSeatPort seats, BukkitPacketPosePort poses) {
        this.seats = Objects.requireNonNull(seats, "seats");
        this.poses = Objects.requireNonNull(poses, "poses");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        poses.releaseLeftover(event.getPlayer());
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent event) {
        seats.removeSeatsIn(event.getChunk());
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        seats.removeSeatsIn(event.getWorld());
    }
}
