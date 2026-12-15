package com.uxplima.uxmessentials.villagers.adapter.inbound.listener;

import java.util.Map;
import java.util.Objects;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.shared.adapter.inbound.gui.GuiText;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.villagers.adapter.outbound.VillagerBucketItem;
import com.uxplima.uxmessentials.villagers.domain.VillagersMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VillagerBucketListener implements Listener {

    private final boolean enabled;
    private final String bucketPermission;
    private final VillagerBucketItem bucketItem;
    private final GuiText guiText;

    public VillagerBucketListener(
            boolean enabled, String bucketPermission, VillagerBucketItem bucketItem, GuiText guiText) {
        this.enabled = enabled;
        this.bucketPermission = Objects.requireNonNull(bucketPermission, "bucketPermission");
        this.bucketItem = Objects.requireNonNull(bucketItem, "bucketItem");
        this.guiText = Objects.requireNonNull(guiText, "guiText");
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPickup(PlayerInteractEntityEvent event) {
        if (!enabled
                || event.getHand() != EquipmentSlot.HAND
                || !(event.getRightClicked() instanceof Villager villager)) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.isSneaking() || !player.hasPermission(bucketPermission)) {
            return;
        }
        event.setCancelled(true);
        Component name = guiText.text(BukkitRefs.toRef(player), VillagersMessageKey.VILLAGERS_BUCKET_NAME);
        ItemStack bucket = bucketItem.capture(villager, name);
        villager.remove();
        giveOrDrop(player, villager.getLocation(), bucket);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(PlayerInteractEvent event) {
        if (!enabled || event.getHand() != EquipmentSlot.HAND || event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        ItemStack item = event.getItem();
        Block clicked = event.getClickedBlock();
        if (item == null || clicked == null || !bucketItem.isBucket(item)) {
            return;
        }
        event.setCancelled(true);
        event.setUseItemInHand(Event.Result.DENY);
        placeVillager(clicked.getRelative(event.getBlockFace()).getLocation(), item.clone());
        consumeOne(event.getPlayer());
    }

    private void placeVillager(Location corner, ItemStack captured) {
        World world = corner.getWorld();
        if (world == null) {
            return;
        }
        Location spawnAt = corner.add(0.5, 0.0, 0.5);
        world.spawn(spawnAt, Villager.class, villager -> bucketItem.restore(villager, captured));
    }

    private static void consumeOne(Player player) {
        if (player.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        ItemStack inHand = player.getInventory().getItemInMainHand();
        inHand.setAmount(inHand.getAmount() - 1);
    }

    private static void giveOrDrop(Player player, Location where, ItemStack bucket) {
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(bucket);
        World world = where.getWorld();
        if (world != null) {
            overflow.values().forEach(leftover -> world.dropItemNaturally(where, leftover));
        }
    }
}
