package com.uxplima.uxmessentials.survival.adapter.inbound.listener;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.survival.adapter.outbound.PdcSurvivalToggles;
import com.uxplima.uxmessentials.survival.domain.AutoToolSelector;
import com.uxplima.uxmessentials.survival.domain.AutoToolSelector.HeldTool;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AutoToolListener implements Listener {

    private static final String PERMISSION = ContentPermissions.SURVIVAL_AUTOTOOL;
    private static final int HOTBAR_SIZE = 9;

    private final AutoToolSelector selector;
    private final PdcSurvivalToggles toggles;

    public AutoToolListener(AutoToolSelector selector, PdcSurvivalToggles toggles) {
        this.selector = Objects.requireNonNull(selector, "selector");
        this.toggles = Objects.requireNonNull(toggles, "toggles");
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(BlockDamageEvent event) {
        if (event.getInstaBreak()) {
            return;
        }
        Player player = event.getPlayer();
        if (!player.hasPermission(PERMISSION) || !toggles.autoToolActive(player, true)) {
            return;
        }
        PlayerInventory inventory = player.getInventory();
        OptionalInt best = selector.bestSlot(event.getBlock().getType().name(), readHotbar(inventory));
        best.ifPresent(slot -> {
            if (slot != inventory.getHeldItemSlot()) {
                inventory.setHeldItemSlot(slot);
            }
        });
    }

    private static List<HeldTool> readHotbar(PlayerInventory inventory) {
        List<HeldTool> hotbar = new ArrayList<>(HOTBAR_SIZE);
        for (int slot = 0; slot < HOTBAR_SIZE; slot++) {
            ItemStack item = inventory.getItem(slot);
            if (item != null && !item.getType().isAir()) {
                hotbar.add(new HeldTool(slot, item.getType().name()));
            }
        }
        return hotbar;
    }
}
