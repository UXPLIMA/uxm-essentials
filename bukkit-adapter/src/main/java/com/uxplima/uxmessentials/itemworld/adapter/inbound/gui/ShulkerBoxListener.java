package com.uxplima.uxmessentials.itemworld.adapter.inbound.gui;

import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.itemworld.application.ItemworldConfig;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.permission.ItemworldPermissions;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ShulkerBoxListener implements Listener {

    private static final String PERMISSION = ItemworldPermissions.ITEMWORLD_SHULKER;

    private final ShulkerBoxView view;
    private final ItemworldConfig config;

    public ShulkerBoxListener(ShulkerBoxView view, ItemworldConfig config) {
        this.view = Objects.requireNonNull(view, "view");
        this.config = Objects.requireNonNull(config, "config");
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (!config.shulkersEnabled() || event.getHand() != EquipmentSlot.HAND || !isRightClick(event.getAction())) {
            return;
        }
        ItemStack hand = event.getItem();
        if (!ShulkerMenuPolicy.isShulker(hand)) {
            return;
        }
        Player player = event.getPlayer();
        if (config.shulkersRequireSneak() && !player.isSneaking()) {
            return;
        }
        if (!player.hasPermission(PERMISSION)) {
            return;
        }
        event.setCancelled(true);
        view.open(player, BukkitRefs.toRef(player));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        ShulkerBoxHolder holder = holderOf(event.getView().getTopInventory());
        if (holder != null && ShulkerMenuPolicy.clickBlocked(event, holder.sourceSlot())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        ShulkerBoxHolder holder = holderOf(event.getView().getTopInventory());
        if (holder != null && ShulkerMenuPolicy.dragBlocked(event, holder.sourceSlot())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        ShulkerBoxHolder holder = holderOf(event.getView().getTopInventory());
        if (holder != null && event.getPlayer() instanceof Player closer) {
            view.onClose(holder, closer);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        view.onQuit(event.getPlayer());
    }

    private static boolean isRightClick(Action action) {
        return action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK;
    }

    private static @Nullable ShulkerBoxHolder holderOf(Inventory inventory) {
        InventoryHolder holder = inventory.getHolder();
        return holder instanceof ShulkerBoxHolder shulker ? shulker : null;
    }
}
