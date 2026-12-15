package com.uxplima.uxmessentials.shared.adapter.inbound.hop;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.hop.HopArrival;
import com.uxplima.uxmessentials.shared.application.hop.HopResolvers;

public final class HopArrivalListener implements Listener {

    private final HopArrival arrival;
    private final HopResolvers resolvers;

    public HopArrivalListener(HopArrival arrival, HopResolvers resolvers) {
        this.arrival = Objects.requireNonNull(arrival, "arrival");
        this.resolvers = Objects.requireNonNull(resolvers, "resolvers");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        if (resolvers.isEmpty()) {
            return;
        }
        arrival.onArrival(BukkitRefs.toRef(event.getPlayer()));
    }
}
