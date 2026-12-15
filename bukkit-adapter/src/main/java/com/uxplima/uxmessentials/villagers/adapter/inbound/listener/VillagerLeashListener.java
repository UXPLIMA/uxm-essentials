package com.uxplima.uxmessentials.villagers.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VillagerLeashListener implements Listener {

    private final boolean enabled;
    private final String leashPermission;

    public VillagerLeashListener(boolean enabled, String leashPermission) {
        this.enabled = enabled;
        this.leashPermission = Objects.requireNonNull(leashPermission, "leashPermission");
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (!enabled
                || event.getHand() != EquipmentSlot.HAND
                || !(event.getRightClicked() instanceof Villager villager)) {
            return;
        }
        Player player = event.getPlayer();
        if (villager.isLeashed()
                || player.getInventory().getItemInMainHand().getType() != Material.LEAD
                || !player.hasPermission(leashPermission)) {
            return;
        }
        if (!villager.setLeashHolder(player)) {
            return;
        }
        event.setCancelled(true);
        consumeOneLead(player);
    }

    private static void consumeOneLead(Player player) {
        if (player.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        ItemStack inHand = player.getInventory().getItemInMainHand();
        inHand.setAmount(inHand.getAmount() - 1);
    }
}
