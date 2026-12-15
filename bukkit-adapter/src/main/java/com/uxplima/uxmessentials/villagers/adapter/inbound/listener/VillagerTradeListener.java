package com.uxplima.uxmessentials.villagers.adapter.inbound.listener;

import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import io.papermc.paper.event.player.PlayerTradeEvent;

import com.uxplima.uxmessentials.villagers.adapter.outbound.VillagerTrades;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VillagerTradeListener implements Listener {

    private final boolean infiniteTrading;
    private final boolean instantRestock;

    public VillagerTradeListener(boolean infiniteTrading, boolean instantRestock) {
        this.infiniteTrading = infiniteTrading;
        this.instantRestock = instantRestock;
    }

    @EventHandler(ignoreCancelled = true)
    public void onTrade(PlayerTradeEvent event) {
        if (!(event.getVillager() instanceof Villager villager)) {
            return;
        }
        if (infiniteTrading) {
            VillagerTrades.restockAll(villager);
            event.setIncreaseTradeUses(false);
        } else if (instantRestock) {
            VillagerTrades.restock(event.getTrade());
            event.setIncreaseTradeUses(false);
        }
    }
}
