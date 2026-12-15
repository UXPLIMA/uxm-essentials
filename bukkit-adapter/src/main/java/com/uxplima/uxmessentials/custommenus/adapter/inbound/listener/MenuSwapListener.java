package com.uxplima.uxmessentials.custommenus.adapter.inbound.listener;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;

import com.uxplima.uxmlib.menu.Menus;

public final class MenuSwapListener implements Listener {

    private final Menus menus;
    private final Supplier<Optional<String>> swapMenu;
    private final Supplier<List<String>> menuNames;

    public MenuSwapListener(Menus menus, Supplier<Optional<String>> swapMenu, Supplier<List<String>> menuNames) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.swapMenu = Objects.requireNonNull(swapMenu, "swapMenu");
        this.menuNames = Objects.requireNonNull(menuNames, "menuNames");
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        Optional<String> menu = swapMenu.get();
        if (menu.isEmpty() || !menuNames.get().contains(menu.get())) {
            return;
        }
        event.setCancelled(true);
        menus.open(event.getPlayer(), menu.get(), null);
    }
}
