package com.uxplima.uxmessentials.custommenus.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.uxmessentials.custommenus.adapter.MenuEditLocks;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MenuEditLockListener implements Listener {

    private final MenuEditLocks locks;

    public MenuEditLockListener(MenuEditLocks locks) {
        this.locks = Objects.requireNonNull(locks, "locks");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        locks.release(event.getPlayer().getUniqueId());
    }
}
