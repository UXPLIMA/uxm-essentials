package com.uxplima.uxmessentials.poses.adapter.outbound;

import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.poses.application.port.SeatHandle;
import com.uxplima.uxmessentials.poses.application.port.SeatPort;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitSeatPort implements SeatPort {

    private static final String SEAT_KEY = "poses_seat";

    private static final double SEAT_MOUNT_OFFSET = 0.05;

    private final Plugin plugin;
    private final Scheduler scheduler;
    private final Logger log;
    private final NamespacedKey seatKey;
    private final ConcurrentHashMap<String, LiveSeat> live = new ConcurrentHashMap<>();

    public BukkitSeatPort(Plugin plugin, Scheduler scheduler, Logger log) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.seatKey = new NamespacedKey(plugin, SEAT_KEY);
    }

    @Override
    public SeatHandle spawnSeat(Position seat, float yaw) {
        Objects.requireNonNull(seat, "seat");
        String id = UUID.randomUUID().toString();
        LiveSeat entry = new LiveSeat(seat);
        live.put(id, entry);
        scheduler.onRegion(seat, () -> spawnEntity(id, entry, seat, yaw));
        return SeatHandle.of(id);
    }

    private void spawnEntity(String id, LiveSeat entry, Position seat, float yaw) {
        World world = plugin.getServer().getWorld(seat.world().uid());
        if (world == null) {
            live.remove(id);
            log.warn("poses seat skipped. World {} is not loaded", seat.world().name());
            return;
        }
        Location at = BukkitRefs.toLocation(world, seat);
        at.setYaw(yaw);
        at.setY(at.getY() + SEAT_MOUNT_OFFSET);
        entry.attach(world.spawn(at, ArmorStand.class, stand -> configureSeat(stand, id)));
    }

    private void configureSeat(ArmorStand stand, String id) {
        stand.setInvisible(true);
        stand.setSmall(true);
        stand.setMarker(true);
        stand.setBasePlate(false);
        stand.setArms(false);
        stand.setGravity(false);
        stand.setAI(false);
        stand.setCollidable(false);
        stand.setInvulnerable(true);
        stand.setSilent(true);
        stand.setPersistent(false);
        stand.getPersistentDataContainer().set(seatKey, PersistentDataType.STRING, id);
    }

    @Override
    public void mount(PlayerRef rider, SeatHandle seat) {
        Objects.requireNonNull(rider, "rider");
        Objects.requireNonNull(seat, "seat");
        LiveSeat entry = live.get(seat.id());
        if (entry == null) {
            return;
        }
        scheduler.onRegion(entry.position(), () -> {
            Entity stand = entry.entity();
            Player player = plugin.getServer().getPlayer(rider.uuid());
            if (stand != null && stand.isValid() && player != null) {
                stand.addPassenger(player);
            }
        });
    }

    @Override
    public void mountOnPlayer(PlayerRef rider, PlayerRef target) {
        Objects.requireNonNull(rider, "rider");
        Objects.requireNonNull(target, "target");
        scheduler.onEntity(target, () -> {
            Player carrier = plugin.getServer().getPlayer(target.uuid());
            Player passenger = plugin.getServer().getPlayer(rider.uuid());
            if (carrier != null && carrier.isValid() && passenger != null) {
                carrier.addPassenger(passenger);
            }
        });
    }

    @Override
    public void removeSeat(SeatHandle seat) {
        Objects.requireNonNull(seat, "seat");
        LiveSeat entry = live.remove(seat.id());
        if (entry == null) {
            return;
        }
        scheduler.onRegion(entry.position(), () -> removeIfValid(entry.entity()));
    }

    @Override
    public void dismount(PlayerRef rider) {
        Objects.requireNonNull(rider, "rider");
        scheduler.onEntity(rider, () -> {
            Player player = plugin.getServer().getPlayer(rider.uuid());
            if (player != null && player.isInsideVehicle()) {
                player.leaveVehicle();
            }
        });
    }

    @Override
    public boolean isOccupied(Position seat) {
        Objects.requireNonNull(seat, "seat");
        return live.values().stream().anyMatch(entry -> entry.position().sameBlock(seat));
    }

    @Override
    public int sweepOrphans() {
        int[] removed = {0};
        scheduler.onGlobal(() -> {
            for (World world : plugin.getServer().getWorlds()) {
                for (Entity entity : world.getEntities()) {
                    if (isSeat(entity)) {
                        removed[0]++;
                        scheduler.onRegion(BukkitRefs.toPosition(entity.getLocation()), () -> removeIfValid(entity));
                    }
                }
            }
        });
        live.clear();
        return removed[0];
    }

    public void removeAll() {
        for (LiveSeat entry : live.values()) {
            scheduler.onRegion(entry.position(), () -> removeIfValid(entry.entity()));
        }
        live.clear();
    }

    public void removeSeatsIn(Chunk chunk) {
        Objects.requireNonNull(chunk, "chunk");
        removeTagged(Arrays.asList(chunk.getEntities()));
    }

    public void removeSeatsIn(World world) {
        Objects.requireNonNull(world, "world");
        removeTagged(world.getEntities());
    }

    private void removeTagged(Iterable<Entity> entities) {
        for (Entity entity : entities) {
            if (isSeat(entity)) {
                forget(entity);
                removeIfValid(entity);
            }
        }
    }

    private void forget(Entity entity) {
        String id = entity.getPersistentDataContainer().get(seatKey, PersistentDataType.STRING);
        if (id != null) {
            live.remove(id);
        }
    }

    private boolean isSeat(Entity entity) {
        return entity.getPersistentDataContainer().has(seatKey, PersistentDataType.STRING);
    }

    private static void removeIfValid(@Nullable Entity entity) {
        if (entity != null && entity.isValid()) {
            entity.remove();
        }
    }

    private static final class LiveSeat {
        private final Position position;
        private volatile @Nullable Entity entity;

        LiveSeat(Position position) {
            this.position = position;
        }

        Position position() {
            return position;
        }

        @Nullable Entity entity() {
            return entity;
        }

        void attach(Entity entity) {
            this.entity = entity;
        }
    }
}
