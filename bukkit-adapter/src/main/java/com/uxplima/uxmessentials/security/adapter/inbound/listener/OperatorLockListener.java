package com.uxplima.uxmessentials.security.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.server.RemoteServerCommandEvent;
import org.bukkit.event.server.ServerCommandEvent;

import com.uxplima.uxmessentials.security.adapter.OperatorLock;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class OperatorLockListener implements Listener {

    private final OperatorLock lock;

    public OperatorLockListener(OperatorLock lock) {
        this.lock = Objects.requireNonNull(lock, "lock");
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        lock.enforce(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        if (lock.enforce(event.getPlayer()) || lock.refuses(event.getPlayer(), event.getMessage())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onServerCommand(ServerCommandEvent event) {
        if (lock.refuses(event.getSender(), event.getCommand())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onRemoteCommand(RemoteServerCommandEvent event) {
        if (lock.refuses(event.getSender(), event.getCommand())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void afterPlayerCommand(PlayerCommandPreprocessEvent event) {
        lock.sweepSoon();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void afterServerCommand(ServerCommandEvent event) {
        lock.sweepSoon();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void afterRemoteCommand(RemoteServerCommandEvent event) {
        lock.sweepSoon();
    }
}
