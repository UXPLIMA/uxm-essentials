package com.uxplima.uxmessentials.villagers.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;

import com.uxplima.uxmessentials.shared.adapter.inbound.command.CommandFeedback;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.villagers.adapter.outbound.PdcVillagerFlags;
import com.uxplima.uxmessentials.villagers.domain.VillagersMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class DisableTradesListener implements Listener {

    private final boolean disableGlobally;
    private final PdcVillagerFlags flags;
    private final CommandFeedback feedback;

    public DisableTradesListener(boolean disableGlobally, PdcVillagerFlags flags, Messages messages) {
        this.disableGlobally = disableGlobally;
        this.flags = Objects.requireNonNull(flags, "flags");
        this.feedback = new CommandFeedback(Objects.requireNonNull(messages, "messages"));
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !(event.getRightClicked() instanceof Villager villager)) {
            return;
        }
        if (disableGlobally || flags.tradesDisabled(villager)) {
            event.setCancelled(true);
            feedback.send(event.getPlayer(), VillagersMessageKey.VILLAGERS_TRADES_DISABLED);
        }
    }
}
