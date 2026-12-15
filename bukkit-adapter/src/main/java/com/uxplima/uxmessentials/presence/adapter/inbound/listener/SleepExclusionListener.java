package com.uxplima.uxmessentials.presence.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerBedEnterEvent;

import com.uxplima.uxmessentials.presence.application.port.PresenceStore;
import com.uxplima.uxmessentials.presence.domain.PlayerPresence;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SleepExclusionListener implements Listener {

    private final PresenceStore store;
    private final Scheduler scheduler;

    public SleepExclusionListener(PresenceStore store, Scheduler scheduler) {
        this.store = Objects.requireNonNull(store, "store");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBedEnter(PlayerBedEnterEvent event) {
        if (!event.enterAction().canSleep().success()) {
            return;
        }
        scheduler.onGlobal(() -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                PlayerRef ref = BukkitRefs.toRef(player);
                PlayerPresence presence = store.current(ref);
                boolean ignored = presence.afk() || presence.vanished();
                scheduler.onEntity(ref, () -> applyTo(ref, ignored));
            }
        });
    }

    private void applyTo(PlayerRef ref, boolean ignored) {
        Player player = Bukkit.getPlayer(ref.uuid());
        if (player != null && player.isOnline()) {
            player.setSleepingIgnored(ignored);
        }
    }
}
