package com.uxplima.uxmessentials.survival.adapter.inbound.listener;

import java.util.Map;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class FarmAssistListener implements Listener {

    private static final String PERMISSION = ContentPermissions.SURVIVAL_FARMASSIST;

    private final Map<Material, Material> cropToSeed;

    public FarmAssistListener(Map<Material, Material> cropToSeed) {
        this.cropToSeed = Map.copyOf(Objects.requireNonNull(cropToSeed, "cropToSeed"));
    }

    @EventHandler(ignoreCancelled = true)
    public void onHarvest(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }
        Material seed = cropToSeed.get(block.getType());
        Player player = event.getPlayer();
        if (seed == null || !player.hasPermission(PERMISSION) || !isMature(block)) {
            return;
        }
        event.setCancelled(true);
        harvestAndReplant(block, seed, player);
    }

    private void harvestAndReplant(Block block, Material seed, Player player) {
        Material crop = block.getType();
        boolean replant = consumeSeed(player, seed);
        block.breakNaturally();
        if (replant) {
            block.setType(crop);
            if (block.getBlockData() instanceof Ageable fresh) {
                fresh.setAge(0);
                block.setBlockData(fresh);
            }
        }
    }

    private static boolean isMature(Block block) {
        return block.getBlockData() instanceof Ageable age && age.getAge() >= age.getMaximumAge();
    }

    private static boolean consumeSeed(Player player, Material seed) {
        PlayerInventory inventory = player.getInventory();
        return inventory.removeItem(new ItemStack(seed, 1)).isEmpty();
    }
}
