package com.uxplima.uxmessentials.villagers.adapter.outbound;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;

import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.villagers.domain.FollowRange;
import com.uxplima.uxmessentials.villagers.domain.VillagersMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VillagerFollowService {

    private static final Duration FOLLOW_PERIOD = Duration.ofMillis(500);

    private final Server server;
    private final Scheduler scheduler;
    private final PdcVillagerFlags flags;
    private final VillagerMover mover;
    private final FollowRange range;
    private final double speed;
    private final CommandFeedback feedback;
    private final boolean enabled;
    private final ConcurrentHashMap<UUID, UUID> sessions = new ConcurrentHashMap<>();

    public VillagerFollowService(
            Server server,
            Scheduler scheduler,
            PdcVillagerFlags flags,
            VillagerMover mover,
            FollowRange range,
            double speed,
            Messages messages,
            boolean enabled) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.flags = Objects.requireNonNull(flags, "flags");
        this.mover = Objects.requireNonNull(mover, "mover");
        this.range = Objects.requireNonNull(range, "range");
        this.speed = speed;
        this.feedback = new CommandFeedback(Objects.requireNonNull(messages, "messages"));
        this.enabled = enabled;
    }

    public AutoCloseable start() {
        if (!enabled) {
            return () -> {};
        }
        AutoCloseable task = scheduler.repeatGlobal(this::tick, FOLLOW_PERIOD, FOLLOW_PERIOD);
        return () -> {
            try {
                task.close();
            } finally {
                sessions.clear();
            }
        };
    }

    public int followingCount(UUID ownerId) {
        Objects.requireNonNull(ownerId, "ownerId");
        int following = 0;
        for (UUID owner : sessions.values()) {
            if (ownerId.equals(owner)) {
                following++;
            }
        }
        return following;
    }

    public boolean isFollowing(UUID villagerId) {
        return sessions.containsKey(Objects.requireNonNull(villagerId, "villagerId"));
    }

    public void toggle(Player player, PlayerRef ref, Villager villager) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(ref, "ref");
        Objects.requireNonNull(villager, "villager");
        scheduler.onEntity(ref, () -> applyToggle(player, villager));
    }

    private void applyToggle(Player player, Villager villager) {
        if (flags.followOwner(villager) != null) {
            flags.clearFollowOwner(villager);
            sessions.remove(villager.getUniqueId());
            mover.stop(villager);
            sendIfOnline(player, VillagersMessageKey.VILLAGERS_FOLLOW_STOPPED);
            return;
        }
        flags.setFollowOwner(villager, player.getUniqueId());
        sessions.put(villager.getUniqueId(), player.getUniqueId());
        sendIfOnline(player, VillagersMessageKey.VILLAGERS_FOLLOW_STARTED);
    }

    public void tick() {
        for (Map.Entry<UUID, UUID> session : sessions.entrySet()) {
            advanceSession(session.getKey(), session.getValue());
        }
    }

    private void advanceSession(UUID villagerId, UUID ownerId) {
        if (!(server.getEntity(villagerId) instanceof Villager villager) || !villager.isValid()) {
            sessions.remove(villagerId);
            return;
        }
        Player owner = server.getPlayer(ownerId);
        if (owner == null || !owner.isOnline()) {
            return;
        }
        Location ownerLoc = owner.getLocation();
        if (ownerLoc == null) {
            return;
        }
        Location villagerLoc = villager.getLocation();
        World villagerWorld = villagerLoc.getWorld();
        boolean sameWorld = villagerWorld != null && villagerWorld.equals(ownerLoc.getWorld());
        boolean move = range.shouldMove(sameWorld, sameWorld ? villagerLoc.distanceSquared(ownerLoc) : 0.0);
        Position villagerPos = BukkitRefs.toPosition(villagerLoc);
        Position ownerPos = BukkitRefs.toPosition(ownerLoc);
        scheduler.onRegion(villagerPos, () -> walk(villagerId, ownerPos, move));
    }

    private void walk(UUID villagerId, Position ownerPos, boolean move) {
        if (!(server.getEntity(villagerId) instanceof Villager villager) || !villager.isValid()) {
            return;
        }
        if (!move) {
            mover.stop(villager);
            return;
        }
        World world = server.getWorld(ownerPos.world().uid());
        if (world == null) {
            return;
        }
        mover.moveTo(villager, BukkitRefs.toLocation(world, ownerPos), speed);
    }

    private void sendIfOnline(Player player, VillagersMessageKey key) {
        if (player.isOnline()) {
            feedback.send(player, key);
        }
    }
}
