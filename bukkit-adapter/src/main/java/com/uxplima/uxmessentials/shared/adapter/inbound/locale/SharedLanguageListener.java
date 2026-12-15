package com.uxplima.uxmessentials.shared.adapter.inbound.locale;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import com.uxplima.uxmessentials.shared.adapter.outbound.message.SharedLocaleStore;

public final class SharedLanguageListener implements Listener {

    private final SharedLocaleStore store;

    public SharedLanguageListener(SharedLocaleStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        store.settle(event.getPlayer());
    }
}
