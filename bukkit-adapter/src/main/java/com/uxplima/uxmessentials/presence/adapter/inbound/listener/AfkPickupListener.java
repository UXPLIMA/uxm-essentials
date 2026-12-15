package com.uxplima.uxmessentials.presence.adapter.inbound.listener;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerAttemptPickupItemEvent;

import com.uxplima.uxmessentials.presence.application.port.PresenceStore;
import com.uxplima.uxmessentials.presence.domain.PresenceMessageKey;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AfkPickupListener implements Listener {

    private final PresenceStore store;
    private final Notifier notifier;
    private final Set<UUID> notified = ConcurrentHashMap.newKeySet();

    public AfkPickupListener(PresenceStore store, Notifier notifier) {
        this.store = Objects.requireNonNull(store, "store");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onAttemptPickup(PlayerAttemptPickupItemEvent event) {
        if (afkBlocked(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onEntityPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player && afkBlocked(player)) {
            event.setCancelled(true);
        }
    }

    private boolean afkBlocked(Player player) {
        PlayerRef who = BukkitRefs.toRef(player);
        if (!store.current(who).afk()) {
            notified.remove(who.uuid());
            return false;
        }
        if (notified.add(who.uuid())) {
            notifier.send(who, PresenceMessageKey.AFK_PICKUP_BLOCKED);
        }
        return true;
    }
}
