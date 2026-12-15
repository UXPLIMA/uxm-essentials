package com.uxplima.uxmessentials.guard.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryMoveItemEvent;

import com.uxplima.uxmessentials.guard.adapter.GuardRuntime;
import com.uxplima.uxmessentials.guard.domain.BuiltInActions;

public final class HopperListener implements Listener {

    private final GuardRuntime guard;

    public HopperListener(GuardRuntime guard) {
        this.guard = Objects.requireNonNull(guard, "guard");
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onMove(InventoryMoveItemEvent event) {
        Location from = event.getSource().getLocation();
        Location to = event.getDestination().getLocation();
        if (from == null
                || to == null
                || from.getWorld() == null
                || !from.getWorld().equals(to.getWorld())) {
            return;
        }
        Block source = from.getBlock();
        Block target = to.getBlock();
        if (!guard.allowWorld(BuiltInActions.WORLD_HOPPER, source, target)
                || !guard.reachable(to.getBlock(), from.getBlock())) {
            event.setCancelled(true);
        }
    }
}
