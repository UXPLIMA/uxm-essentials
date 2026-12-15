package com.uxplima.uxmessentials.custommenus.adapter.inbound.listener;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmlib.menu.Menus;

public final class MenuOpenerInteractListener implements Listener {

    private final Menus menus;
    private final Supplier<List<String>> menuNames;
    private final OpenerItems openerItems;

    public MenuOpenerInteractListener(Menus menus, Supplier<List<String>> menuNames, OpenerItems openerItems) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.menuNames = Objects.requireNonNull(menuNames, "menuNames");
        this.openerItems = Objects.requireNonNull(openerItems, "openerItems");
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (!isRightClick(event.getAction()) || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        ItemStack item = event.getItem();
        if (item == null || item.getType().isAir()) {
            return;
        }
        Optional<String> menuId = openerItems.menuOf(item);
        if (menuId.isEmpty() || !menuNames.get().contains(menuId.get())) {
            return;
        }
        event.setCancelled(true);
        menus.open(event.getPlayer(), menuId.get(), null);
    }

    private static boolean isRightClick(Action action) {
        return action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK;
    }
}
