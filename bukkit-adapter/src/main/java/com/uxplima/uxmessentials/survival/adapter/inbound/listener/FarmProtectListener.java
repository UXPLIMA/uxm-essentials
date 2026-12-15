package com.uxplima.uxmessentials.survival.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.player.PlayerInteractEvent;

import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.survival.adapter.outbound.PdcSurvivalToggles;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class FarmProtectListener implements Listener {

    private static final String PERMISSION = ContentPermissions.SURVIVAL_FARMPROTECT;

    private final PdcSurvivalToggles toggles;

    public FarmProtectListener(PdcSurvivalToggles toggles) {
        this.toggles = Objects.requireNonNull(toggles, "toggles");
    }

    @EventHandler(ignoreCancelled = true)
    public void onTrample(PlayerInteractEvent event) {
        if (event.getAction() != Action.PHYSICAL) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block != null && block.getType() == Material.FARMLAND && protects(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onLandOn(EntityChangeBlockEvent event) {
        if (event.getBlock().getType() != Material.FARMLAND) {
            return;
        }
        if (event.getEntity() instanceof Player player && protects(player)) {
            event.setCancelled(true);
        }
    }

    private boolean protects(Player player) {
        return player.hasPermission(PERMISSION) && toggles.farmProtectActive(player, true);
    }
}
