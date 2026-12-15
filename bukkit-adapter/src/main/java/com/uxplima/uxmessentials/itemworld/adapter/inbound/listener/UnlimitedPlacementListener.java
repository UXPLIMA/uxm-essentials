package com.uxplima.uxmessentials.itemworld.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.itemworld.adapter.outbound.UnlimitedPlacementStore;
import com.uxplima.uxmessentials.itemworld.application.ItemworldConfig;
import com.uxplima.uxmessentials.itemworld.domain.SubFeatureGroup;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UnlimitedPlacementListener implements Listener {

    private final UnlimitedPlacementStore store;
    private final ItemworldConfig config;

    public UnlimitedPlacementListener(UnlimitedPlacementStore store, ItemworldConfig config) {
        this.store = Objects.requireNonNull(store, "store");
        this.config = Objects.requireNonNull(config, "config");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!config.commandEnabled(SubFeatureGroup.MOB_ENTITY, "unlimited")) {
            return;
        }
        Player player = event.getPlayer();
        PlayerRef who = BukkitRefs.toRef(player);
        if (!store.enabled(who)) {
            return;
        }
        ItemStack inHand = event.getItemInHand();
        if (inHand.getType().isAir()) {
            return;
        }
        ItemStack refill = inHand.clone();
        refill.setAmount(inHand.getMaxStackSize());
        player.getInventory().setItem(event.getHand(), refill);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        store.forget(BukkitRefs.toRef(event.getPlayer()));
    }
}
