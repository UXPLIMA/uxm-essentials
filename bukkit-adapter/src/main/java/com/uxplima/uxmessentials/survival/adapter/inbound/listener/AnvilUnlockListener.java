package com.uxplima.uxmessentials.survival.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.view.AnvilView;

import com.uxplima.uxmessentials.survival.application.SurvivalConfig.AnvilUnlocker;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AnvilUnlockListener implements Listener {

    private final boolean removeLevelLimit;
    private final boolean removeCostLimit;

    public AnvilUnlockListener(AnvilUnlocker config) {
        Objects.requireNonNull(config, "config");
        this.removeLevelLimit = config.removeLevelLimit();
        this.removeCostLimit = config.removeCostLimit();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        applyTo(event.getView());
    }

    void applyTo(AnvilView view) {
        if (removeLevelLimit) {
            view.setMaximumRepairCost(Integer.MAX_VALUE);
        }
        if (removeCostLimit) {
            view.setRepairCost(0);
        }
    }
}
