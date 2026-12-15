package com.uxplima.uxmessentials.security.adapter.inbound.gui;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.uxmlib.menu.Menus;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PinKeypadWindowListener implements Listener {

    private final Menus menus;
    private final PinKeypadView view;

    public PinKeypadWindowListener(Menus menus, PinKeypadView view) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.view = Objects.requireNonNull(view, "view");
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!isKeypad(event.getInventory())) {
            return;
        }
        UUID viewer = event.getPlayer().getUniqueId();
        if (view.hasOpenInFlight(viewer)) {
            return;
        }
        view.closed(viewer);
    }

    @EventHandler
    public void onOpen(InventoryOpenEvent event) {
        if (isKeypad(event.getInventory())) {
            view.openLanded(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        view.forget(event.getPlayer().getUniqueId());
    }

    private boolean isKeypad(org.bukkit.inventory.Inventory inventory) {
        return menus.menuIdOf(inventory).filter(PinKeypadView::isKeypadSpec).isPresent();
    }
}
