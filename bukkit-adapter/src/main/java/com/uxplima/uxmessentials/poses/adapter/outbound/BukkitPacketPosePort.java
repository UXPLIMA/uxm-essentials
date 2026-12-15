package com.uxplima.uxmessentials.poses.adapter.outbound;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Bed;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import com.destroystokyo.paper.profile.ProfileProperty;
import com.uxplima.uxmessentials.poses.application.port.PosePort;
import com.uxplima.uxmessentials.poses.domain.PoseType;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.packet.npc.EquipmentSlot;
import com.uxplima.uxmlib.packet.npc.NpcPackets;
import com.uxplima.uxmlib.packet.npc.NpcPose;
import com.uxplima.uxmlib.packet.tablist.TabSkin;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitPacketPosePort implements PosePort {

    private static final int VIEW_RANGE = 64;

    private static final double LAY_HEIGHT = 0.1125;

    private static final double BELLYFLOP_HEIGHT = -0.19;

    private static final float SPIN_PITCH = -90f;

    private static final List<Duration> LAY_SETTLE = List.of(Duration.ofMillis(50), Duration.ofMillis(100));

    private static final Map<EquipmentSlot, ItemStack> NOTHING_WORN = Map.of();

    private static final Map<EquipmentSlot, org.bukkit.inventory.EquipmentSlot> WORN_SLOTS = Map.of(
            EquipmentSlot.MAINHAND, org.bukkit.inventory.EquipmentSlot.HAND,
            EquipmentSlot.OFFHAND, org.bukkit.inventory.EquipmentSlot.OFF_HAND,
            EquipmentSlot.HEAD, org.bukkit.inventory.EquipmentSlot.HEAD,
            EquipmentSlot.CHEST, org.bukkit.inventory.EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, org.bukkit.inventory.EquipmentSlot.LEGS,
            EquipmentSlot.FEET, org.bukkit.inventory.EquipmentSlot.FEET);

    private final Server server;
    private final Scheduler scheduler;
    private final NpcPackets packets;
    private final Logger log;
    private final ConcurrentHashMap<UUID, Copy> copies = new ConcurrentHashMap<>();
    private final AutoCloseable tickTask;
    private final NamespacedKey leftover;

    public BukkitPacketPosePort(
            Server server,
            Scheduler scheduler,
            NpcPackets packets,
            Logger log,
            int refreshIntervalTicks,
            NamespacedKey leftover) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.packets = Objects.requireNonNull(packets, "packets");
        this.log = Objects.requireNonNull(log, "log");
        this.leftover = Objects.requireNonNull(leftover, "leftover");
        Duration period = Duration.ofMillis(Math.max(1L, refreshIntervalTicks) * 50L);
        this.tickTask = scheduler.repeatGlobal(this::tick, period, period);
    }

    @Override
    public void applyPose(PlayerRef who, PoseType pose) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(pose, "pose");
        if (pose != PoseType.LAY && pose != PoseType.BELLYFLOP && pose != PoseType.SPIN) {
            throw new IllegalArgumentException("BukkitPacketPosePort renders only the free poses, not " + pose);
        }
        Player player = server.getPlayer(who.uuid());
        if (player == null) {
            return;
        }
        Location at = Objects.requireNonNull(player.getLocation(), "player location");
        Copy copy = new Copy(
                packets.allocateEntityId(),
                UUID.randomUUID(),
                copyName(),
                pose,
                skinOf(player),
                at.getX(),
                at.getY() + height(pose),
                at.getZ(),
                at.getYaw(),
                at.getWorld().getMinHeight());
        copies.put(who.uuid(), copy);
        if (!alreadyInvisible(player)) {
            takeInvisibility(player, copy);
        }
        scheduler.onGlobal(() -> refresh(who.uuid(), copy));
    }

    @Override
    public void clearPose(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Copy copy = copies.remove(who.uuid());
        if (copy == null) {
            return;
        }
        Player player = server.getPlayer(who.uuid());
        if (player != null && copy.ownsInvisibility) {
            giveInvisibilityBack(player);
        }
        scheduler.onGlobal(() -> {
            for (UUID viewerId : copy.viewers) {
                Player viewer = server.getPlayer(viewerId);
                if (viewer != null) {
                    hideFrom(viewer, copy, player);
                }
            }
            copy.viewers.clear();
        });
    }

    public void shutdown() {
        copies.forEach((ownerId, copy) -> {
            Player owner = server.getPlayer(ownerId);
            if (owner != null && copy.ownsInvisibility) {
                try {
                    giveInvisibilityBack(owner);
                } catch (RuntimeException failed) {
                    log.error("failed to make a poser visible again on stop", failed);
                }
            }
        });
        try {
            tickTask.close();
        } catch (Exception failure) {
            log.error("failed to cancel the poses refresh task", failure);
        }
        copies.clear();
    }

    @Override
    public boolean reveal(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Player player = server.getPlayer(who.uuid());
        if (player == null || copies.containsKey(who.uuid())) {
            return false;
        }
        boolean leftUnseen = player.isInvisible()
                && player.getGameMode() != GameMode.SPECTATOR
                && !player.hasPotionEffect(PotionEffectType.INVISIBILITY);
        boolean marked = player.getPersistentDataContainer().has(leftover);
        if (!leftUnseen && !marked) {
            return false;
        }
        giveInvisibilityBack(player);
        return true;
    }

    public void releaseLeftover(Player player) {
        Objects.requireNonNull(player, "player");
        if (!copies.containsKey(player.getUniqueId())
                && player.getPersistentDataContainer().has(leftover)) {
            giveInvisibilityBack(player);
        }
    }

    private static boolean alreadyInvisible(Player player) {
        return player.isInvisible()
                || player.getGameMode() == GameMode.SPECTATOR
                || player.hasPotionEffect(PotionEffectType.INVISIBILITY);
    }

    private void takeInvisibility(Player owner, Copy copy) {
        owner.getPersistentDataContainer().set(leftover, PersistentDataType.BYTE, (byte) 1);
        owner.setInvisible(true);
        copy.ownsInvisibility = true;
    }

    private void giveInvisibilityBack(Player owner) {
        owner.setInvisible(false);
        owner.getPersistentDataContainer().remove(leftover);
        PotionEffect potion = owner.getPotionEffect(PotionEffectType.INVISIBILITY);
        if (potion != null) {
            owner.removePotionEffect(PotionEffectType.INVISIBILITY);
            owner.addPotionEffect(potion);
        }
    }

    public boolean isRendering(UUID id) {
        return copies.containsKey(Objects.requireNonNull(id, "id"));
    }

    public void tick() {
        copies.forEach(this::refresh);
    }

    private void refresh(UUID ownerId, Copy copy) {
        Player owner = server.getPlayer(ownerId);
        if (owner == null) {
            return;
        }
        if (!owner.isInvisible()) {
            takeInvisibility(owner, copy);
        }
        Set<UUID> current = new HashSet<>();
        for (Player viewer : server.getOnlinePlayers()) {
            if (!inRange(viewer, owner)) {
                continue;
            }
            current.add(viewer.getUniqueId());
            if (copy.viewers.add(viewer.getUniqueId())) {
                showTo(viewer, copy, owner);
            } else {
                packets.send(viewer, packets.equipment(owner.getEntityId(), NOTHING_WORN));
            }
        }
        copy.viewers.removeIf(viewerId -> {
            if (current.contains(viewerId)) {
                return false;
            }
            Player gone = server.getPlayer(viewerId);
            if (gone != null) {
                hideFrom(gone, copy, owner);
            }
            return true;
        });
    }

    private void showTo(Player viewer, Copy copy, Player owner) {
        if (copy.pose == PoseType.LAY) {
            viewer.sendBlockChange(bedLocation(owner.getWorld(), copy), bedFacing(copy.yaw));
        }
        List<Object> shown = new ArrayList<>();
        shown.add(packets.tabAdd(copy.profileId, copy.name, copy.skin, false));
        shown.add(packets.spawnPlayer(copy.entityId, copy.profileId, copy.x, copy.y, copy.z, copy.yaw, 0f));
        shown.add(packets.team(copy.name, copy.name, null, false, true));
        shown.add(packets.pose(copy.entityId, npcPose(copy.pose)));
        shown.add(packets.equipment(copy.entityId, wornBy(owner)));
        shown.add(packets.equipment(owner.getEntityId(), NOTHING_WORN));
        shown.add(packets.headLook(copy.entityId, copy.yaw));
        if (copy.pose == PoseType.LAY) {
            shown.add(packets.sleepingPosition(
                    copy.entityId, (int) Math.floor(copy.x), copy.bedY, (int) Math.floor(copy.z)));
            shown.add(packets.teleport(copy.entityId, copy.x, copy.y, copy.z, copy.yaw, 0f));
        }
        if (copy.pose == PoseType.SPIN) {
            shown.add(packets.spinAttack(copy.entityId, true));
            shown.add(packets.bodyLook(copy.entityId, copy.yaw, SPIN_PITCH));
        }
        packets.send(viewer, packets.bundle(shown));
        if (copy.pose == PoseType.LAY) {
            UUID viewerId = viewer.getUniqueId();
            for (Duration settle : LAY_SETTLE) {
                scheduler.laterGlobal(settle, () -> liftOffTheBed(viewerId, copy));
            }
        }
    }

    private void liftOffTheBed(UUID viewerId, Copy copy) {
        if (!copy.viewers.contains(viewerId)) {
            return;
        }
        Player viewer = server.getPlayer(viewerId);
        if (viewer == null) {
            return;
        }
        packets.send(viewer, packets.teleport(copy.entityId, copy.x, copy.y, copy.z, copy.yaw, 0f));
    }

    private void hideFrom(Player viewer, Copy copy, @Nullable Player owner) {
        List<Object> hidden = new ArrayList<>();
        hidden.add(packets.remove(copy.entityId));
        hidden.add(packets.tabRemove(copy.profileId));
        hidden.add(packets.glowColorRemove(copy.name));
        if (owner != null) {
            hidden.add(packets.equipment(owner.getEntityId(), wornBy(owner)));
        }
        packets.send(viewer, packets.bundle(hidden));
        if (copy.pose == PoseType.LAY && owner != null) {
            Location bed = bedLocation(owner.getWorld(), copy);
            Block real = bed.getBlock();
            viewer.sendBlockChange(bed, real.getBlockData());
        }
    }

    private boolean inRange(Player viewer, Player owner) {
        return viewer.getWorld().equals(owner.getWorld())
                && Objects.requireNonNull(viewer.getLocation(), "viewer location")
                                .distanceSquared(Objects.requireNonNull(owner.getLocation(), "owner location"))
                        <= (double) VIEW_RANGE * VIEW_RANGE;
    }

    private static Location bedLocation(World world, Copy copy) {
        return new Location(world, Math.floor(copy.x), copy.bedY, Math.floor(copy.z));
    }

    private static Bed bedFacing(float yaw) {
        Bed bed = (Bed) Material.WHITE_BED.createBlockData();
        bed.setPart(Bed.Part.HEAD);
        bed.setFacing(facing(yaw));
        return bed;
    }

    private static BlockFace facing(float yaw) {
        int quarter = Math.floorMod(Math.round(yaw / 90f), 4);
        return switch (quarter) {
            case 0 -> BlockFace.NORTH;
            case 1 -> BlockFace.EAST;
            case 2 -> BlockFace.SOUTH;
            default -> BlockFace.WEST;
        };
    }

    private static NpcPose npcPose(PoseType pose) {
        return switch (pose) {
            case LAY -> NpcPose.SLEEPING;
            case BELLYFLOP -> NpcPose.SWIMMING;
            case SPIN -> NpcPose.SPIN_ATTACK;
            default -> throw new IllegalArgumentException("no copy pose for " + pose);
        };
    }

    private static double height(PoseType pose) {
        return switch (pose) {
            case LAY -> LAY_HEIGHT;
            case BELLYFLOP -> BELLYFLOP_HEIGHT;
            default -> 0.0;
        };
    }

    private static Map<EquipmentSlot, ItemStack> wornBy(Player owner) {
        Map<EquipmentSlot, ItemStack> worn = new EnumMap<>(EquipmentSlot.class);
        WORN_SLOTS.forEach(
                (slot, bukkitSlot) -> worn.put(slot, owner.getInventory().getItem(bukkitSlot)));
        return worn;
    }

    private static @Nullable TabSkin skinOf(Player player) {
        for (ProfileProperty property : player.getPlayerProfile().getProperties()) {
            if ("textures".equals(property.getName())) {
                return new TabSkin(property.getValue(), property.getSignature());
            }
        }
        return null;
    }

    private static String copyName() {
        return "uxm" + UUID.randomUUID().toString().replace("-", "").substring(0, 13);
    }

    private static final class Copy {

        private final int entityId;
        private final UUID profileId;
        private final String name;
        private final PoseType pose;
        private final @Nullable TabSkin skin;
        private final double x;
        private final double y;
        private final double z;
        private final float yaw;
        private final int bedY;
        private final Set<UUID> viewers = new HashSet<>();
        private volatile boolean ownsInvisibility;

        private Copy(
                int entityId,
                UUID profileId,
                String name,
                PoseType pose,
                @Nullable TabSkin skin,
                double x,
                double y,
                double z,
                float yaw,
                int bedY) {
            this.entityId = entityId;
            this.profileId = profileId;
            this.name = name;
            this.pose = pose;
            this.skin = skin;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.bedY = bedY;
        }
    }
}
