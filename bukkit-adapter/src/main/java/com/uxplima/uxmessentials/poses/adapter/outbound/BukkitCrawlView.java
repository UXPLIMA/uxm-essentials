package com.uxplima.uxmessentials.poses.adapter.outbound;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;

import com.uxplima.uxmessentials.poses.application.port.CrawlView;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmlib.packet.npc.NpcPackets;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitCrawlView implements CrawlView {

    private static final String BOX_TYPE = "shulker";

    private static final double BOX_HEIGHT = 0.5;

    private final Server server;
    private final NpcPackets packets;
    private final ConcurrentHashMap<UUID, Box> boxes = new ConcurrentHashMap<>();

    public BukkitCrawlView(Server server, NpcPackets packets) {
        this.server = Objects.requireNonNull(server, "server");
        this.packets = Objects.requireNonNull(packets, "packets");
    }

    @Override
    public void hold(PlayerRef who, Position feet) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(feet, "feet");
        Player player = server.getPlayer(who.uuid());
        if (player == null) {
            return;
        }
        if (player.getPose() != Pose.SWIMMING) {
            player.setPose(Pose.SWIMMING, true);
        }
        Box box = boxes.computeIfAbsent(who.uuid(), id -> new Box(packets.allocateEntityId(), UUID.randomUUID()));
        double y = feet.y() + BOX_HEIGHT;
        if (box.spawned) {
            packets.send(player, packets.teleport(box.entityId, feet.x(), y, feet.z(), 0f, 0f));
            return;
        }
        packets.send(
                player,
                packets.bundle(List.of(
                        packets.spawnEntity(box.entityId, box.entityUuid, BOX_TYPE, feet.x(), y, feet.z(), 0f, 0f),
                        packets.sharedFlags(box.entityId, false, false, true),
                        packets.shulkerAttachFace(box.entityId, "up"),
                        packets.shulkerPeek(box.entityId, 0))));
        box.spawned = true;
    }

    @Override
    public void release(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Box box = boxes.remove(who.uuid());
        Player player = server.getPlayer(who.uuid());
        if (player == null) {
            return;
        }
        player.setPose(Pose.STANDING, false);
        if (box != null && box.spawned) {
            packets.send(player, packets.remove(box.entityId));
        }
    }

    private static final class Box {

        private final int entityId;
        private final UUID entityUuid;
        private boolean spawned;

        private Box(int entityId, UUID entityUuid) {
            this.entityId = entityId;
            this.entityUuid = entityUuid;
        }
    }

    public boolean isHolding(UUID who) {
        @Nullable Box box = boxes.get(Objects.requireNonNull(who, "who"));
        return box != null && box.spawned;
    }
}
