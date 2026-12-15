package com.uxplima.uxmessentials.poses.adapter.inbound.listener;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;

import com.uxplima.uxmessentials.poses.application.PoseSessions;
import com.uxplima.uxmessentials.poses.application.StopPose;
import com.uxplima.uxmessentials.poses.domain.PoseSession;
import com.uxplima.uxmessentials.poses.domain.PoseType;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PoseCancelListener implements Listener {

    private final StopPose stopPose;
    private final PoseSessions sessions;

    public PoseCancelListener(StopPose stopPose, PoseSessions sessions) {
        this.stopPose = Objects.requireNonNull(stopPose, "stopPose");
        this.sessions = Objects.requireNonNull(sessions, "sessions");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        PlayerRef who = BukkitRefs.toRef(event.getPlayer());
        stopPose.stop(who, false);
        for (PlayerRef rider : sessions.ridersOf(who)) {
            stopPose.stop(rider, false);
        }
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        endIfPosing(event.getPlayer(), false);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        endIfPosing(event.getEntity(), false);
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        endIfPosing(event.getPlayer(), false);
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            endUnlessCrawling(player);
        }
    }

    @EventHandler
    public void onDismount(EntityDismountEvent event) {
        if (event.getEntity() instanceof Player player) {
            endIfPosing(player, true);
        }
    }

    @EventHandler
    public void onSneak(PlayerToggleSneakEvent event) {
        if (event.isSneaking()) {
            endIfPosing(event.getPlayer(), true);
        }
    }

    private void endIfPosing(Player player, boolean allowReturn) {
        PlayerRef who = BukkitRefs.toRef(player);
        if (sessions.isPosing(who)) {
            stopPose.stop(who, allowReturn);
        }
    }

    private void endUnlessCrawling(Player player) {
        PlayerRef who = BukkitRefs.toRef(player);
        Optional<PoseSession> session = sessions.current(who);
        if (session.isPresent() && session.get().type() != PoseType.CRAWL) {
            stopPose.stop(who, true);
        }
    }
}
