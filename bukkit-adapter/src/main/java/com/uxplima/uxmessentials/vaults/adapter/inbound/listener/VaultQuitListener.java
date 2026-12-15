package com.uxplima.uxmessentials.vaults.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.uxmessentials.vaults.adapter.inbound.gui.VaultView;

public final class VaultQuitListener implements Listener {

    private final VaultView view;

    public VaultQuitListener(VaultView view) {
        this.view = Objects.requireNonNull(view, "view");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        view.viewerLeft(event.getPlayer());
    }
}
