package com.uxplima.uxmessentials.moderation.adapter.inbound.listener;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import com.uxplima.uxmessentials.moderation.application.ModerationSessions;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ModerationJoinListener implements Listener {

    private final ModerationSessions sessions;

    public ModerationJoinListener(ModerationSessions sessions) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        sessions.joined(BukkitRefs.toRef(event.getPlayer()), address(event.getPlayer()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerPostRespawnEvent event) {
        sessions.respawned(BukkitRefs.toRef(event.getPlayer()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        sessions.left(BukkitRefs.toRef(event.getPlayer()), address(event.getPlayer()));
    }

    private static Optional<String> address(Player player) {
        InetSocketAddress socket = player.getAddress();
        return socket == null
                ? Optional.empty()
                : Optional.ofNullable(socket.getAddress()).map(InetAddress::getHostAddress);
    }
}
