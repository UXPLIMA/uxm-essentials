package com.uxplima.uxmessentials.invrollback.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import com.uxplima.uxmessentials.invrollback.adapter.inbound.gui.SnapshotRestorer;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class KeptRestoreListener implements Listener {

    private final SnapshotRestorer restorer;

    public KeptRestoreListener(SnapshotRestorer restorer) {
        this.restorer = Objects.requireNonNull(restorer, "restorer");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        restorer.applyKept(BukkitRefs.toRef(event.getPlayer()));
    }
}
