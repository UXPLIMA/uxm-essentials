package com.uxplima.uxmessentials.shared.adapter.inbound.lookup;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import com.uxplima.uxmessentials.shared.application.LiveNameCase;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NameCaseEvidenceListener implements Listener {

    private final LiveNameCase nameCase;

    public NameCaseEvidenceListener(LiveNameCase nameCase) {
        this.nameCase = Objects.requireNonNull(nameCase, "nameCase");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        if (event.getPlayer().getAddress() == null) {
            return;
        }
        nameCase.observe(event.getPlayer().getUniqueId(), event.getPlayer().getName());
    }
}
