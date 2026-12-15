package com.uxplima.uxmessentials.staff.adapter.outbound;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.staff.domain.StaffMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StaffFollowService {

    private final Server server;
    private final Scheduler scheduler;
    private final Notifier notifier;
    private final Logger log;
    private final Predicate<UUID> inStaffMode;
    private final ConcurrentHashMap<UUID, PlayerRef> sessions = new ConcurrentHashMap<>();
    private final AutoCloseable task;

    public StaffFollowService(
            Server server,
            Scheduler scheduler,
            Notifier notifier,
            Logger log,
            Predicate<UUID> inStaffMode,
            int intervalTicks) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.log = Objects.requireNonNull(log, "log");
        this.inStaffMode = Objects.requireNonNull(inStaffMode, "inStaffMode");
        Duration period = Duration.ofMillis(Math.max(1L, intervalTicks) * 50L);
        this.task = scheduler.repeatGlobal(this::tick, period, period);
    }

    public boolean toggle(Player staff, Player target) {
        Objects.requireNonNull(staff, "staff");
        Objects.requireNonNull(target, "target");
        UUID staffId = staff.getUniqueId();
        UUID targetId = target.getUniqueId();
        if (staffId.equals(targetId)) {
            return false;
        }
        PlayerRef current = sessions.get(staffId);
        if (current != null && targetId.equals(current.uuid())) {
            sessions.remove(staffId);
            return false;
        }
        sessions.put(staffId, new PlayerRef(targetId, target.getName()));
        return true;
    }

    public void stop(UUID staffId) {
        sessions.remove(Objects.requireNonNull(staffId, "staffId"));
    }

    public boolean isFollowing(UUID staffId) {
        return sessions.containsKey(Objects.requireNonNull(staffId, "staffId"));
    }

    public void shutdown() {
        try {
            task.close();
        } catch (Exception failure) {
            log.error("failed to cancel the staff follow task", failure);
        }
        sessions.clear();
    }

    public void tick() {
        for (Map.Entry<UUID, PlayerRef> session : sessions.entrySet()) {
            advance(session.getKey(), session.getValue());
        }
    }

    private void advance(UUID staffId, PlayerRef targetRef) {
        scheduler.onEntity(targetRef, () -> snapshotTarget(staffId, targetRef), () -> end(staffId));
    }

    private void snapshotTarget(UUID staffId, PlayerRef targetRef) {
        Player target = server.getPlayer(targetRef.uuid());
        if (target == null || !target.isOnline()) {
            end(staffId);
            return;
        }
        Position snapshot = BukkitRefs.toPosition(Objects.requireNonNull(target.getLocation(), "target location"));
        PlayerRef staffRef = scheduleRef(staffId);
        scheduler.onEntity(staffRef, () -> moveStaff(staffId, targetRef, snapshot), () -> end(staffId));
    }

    private void moveStaff(UUID staffId, PlayerRef targetRef, Position snapshot) {
        Player staff = server.getPlayer(staffId);
        if (staff == null || !staff.isOnline() || !inStaffMode.test(staffId)) {
            end(staffId);
            return;
        }
        Player target = server.getPlayer(targetRef.uuid());
        if (target == null || !staff.canSee(target)) {
            end(staffId);
            return;
        }
        World world = server.getWorld(snapshot.world().uid());
        if (world == null) {
            return;
        }
        var ignored = staff.teleportAsync(BukkitRefs.toLocation(world, snapshot));
    }

    private static PlayerRef scheduleRef(UUID uuid) {
        return new PlayerRef(uuid, uuid.toString());
    }

    private void end(UUID staffId) {
        sessions.remove(staffId);
        scheduler.onEntity(scheduleRef(staffId), () -> notifyEnded(staffId));
    }

    private void notifyEnded(UUID staffId) {
        Player staff = server.getPlayer(staffId);
        if (staff != null && staff.isOnline()) {
            notifier.send(new PlayerRef(staff.getUniqueId(), staff.getName()), StaffMessageKey.STAFF_FOLLOW_ENDED);
        }
    }
}
