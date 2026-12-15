package com.uxplima.uxmessentials.villagers.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;

import com.uxplima.uxmessentials.villagers.adapter.outbound.PdcVillagerFlags;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ClickToTradeListener implements Listener {

    private final boolean disableGlobally;
    private final String tradePermission;
    private final PdcVillagerFlags flags;
    private final TradeOpener opener;

    public ClickToTradeListener(
            boolean disableGlobally, String tradePermission, PdcVillagerFlags flags, TradeOpener opener) {
        this.disableGlobally = disableGlobally;
        this.tradePermission = Objects.requireNonNull(tradePermission, "tradePermission");
        this.flags = Objects.requireNonNull(flags, "flags");
        this.opener = Objects.requireNonNull(opener, "opener");
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !(event.getRightClicked() instanceof Villager villager)) {
            return;
        }
        if (!shouldOpen(event.getPlayer(), villager)) {
            return;
        }
        event.setCancelled(true);
        opener.open(event.getPlayer(), villager);
    }

    boolean shouldOpen(Player player, Villager villager) {
        if (!player.hasPermission(tradePermission)) {
            return false;
        }
        return !(disableGlobally || flags.tradesDisabled(villager));
    }

    @FunctionalInterface
    public interface TradeOpener {

        void open(Player player, Villager villager);
    }
}
