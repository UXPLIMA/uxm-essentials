package com.uxplima.uxmessentials.presence.adapter.inbound.listener;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerMoveEvent;

import io.papermc.paper.event.player.AsyncChatEvent;

import com.uxplima.uxmessentials.presence.application.ClearAfkOnActivity;
import com.uxplima.uxmessentials.presence.domain.ActivityKind;
import com.uxplima.uxmessentials.presence.domain.ActivityPolicy;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PresenceActivityListener implements Listener {

    private final ClearAfkOnActivity clearAfk;
    private final Scheduler scheduler;
    private final ActivityPolicy policy;
    private final double moveThresholdBlocks;

    public PresenceActivityListener(
            ClearAfkOnActivity clearAfk, Scheduler scheduler, ActivityPolicy policy, double moveThresholdBlocks) {
        this.clearAfk = Objects.requireNonNull(clearAfk, "clearAfk");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.moveThresholdBlocks = moveThresholdBlocks;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        classifyMove(event.getFrom(), event.getTo())
                .filter(policy::countsAsActivity)
                .ifPresent(kind -> clearAfk.recordActivity(BukkitRefs.toRef(event.getPlayer())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (policy.countsAsActivity(ActivityKind.FISH)) {
            clearAfk.recordActivity(BukkitRefs.toRef(event.getPlayer()));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        if (!policy.countsAsActivity(ActivityKind.CHAT)) {
            return;
        }
        PlayerRef who = BukkitRefs.toRef(event.getPlayer());
        scheduler.onEntity(who, () -> clearAfk.recordActivity(who));
    }

    private Optional<ActivityKind> classifyMove(Location from, Location to) {
        boolean blockHop = from.getBlockX() != to.getBlockX()
                || from.getBlockY() != to.getBlockY()
                || from.getBlockZ() != to.getBlockZ();
        if (moveThresholdBlocks <= 0.0) {
            return Optional.of(blockHop ? ActivityKind.MOVE : ActivityKind.ROTATE);
        }
        double dx = to.getX() - from.getX();
        double dy = to.getY() - from.getY();
        double dz = to.getZ() - from.getZ();
        double distanceSq = dx * dx + dy * dy + dz * dz;
        if (distanceSq > moveThresholdBlocks * moveThresholdBlocks) {
            return Optional.of(ActivityKind.MOVE);
        }
        return blockHop || distanceSq > 0.0 ? Optional.of(ActivityKind.ROTATE) : Optional.empty();
    }
}
