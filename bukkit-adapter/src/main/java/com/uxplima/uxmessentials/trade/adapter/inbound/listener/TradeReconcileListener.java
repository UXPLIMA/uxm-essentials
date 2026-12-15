package com.uxplima.uxmessentials.trade.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.trade.application.CrossServerTrade;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TradeReconcileListener implements Listener {

    private final Scheduler scheduler;
    private final CrossServerTrade coordinator;

    public TradeReconcileListener(Scheduler scheduler, CrossServerTrade coordinator) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.coordinator = Objects.requireNonNull(coordinator, "coordinator");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        java.util.UUID player = event.getPlayer().getUniqueId();
        scheduler.async(() -> coordinator.reconcile(player));
    }
}
