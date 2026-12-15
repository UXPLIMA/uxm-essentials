package com.uxplima.uxmessentials.customcommands.adapter.inbound.listener;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Warmups.WarmupHandle;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CommandWarmupTracker implements Listener {

    private final ConcurrentHashMap<UUID, Entry> pending = new ConcurrentHashMap<>();

    public void arm(PlayerRef who, Position origin, WarmupHandle handle) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(handle, "handle");
        if (handle.isComplete() || handle.isCancelled()) {
            return;
        }
        Entry previous = pending.put(who.uuid(), new Entry(origin, handle));
        if (previous != null && previous.handle() != handle) {
            previous.handle().supersede();
        }
    }

    public void supersede(UUID who) {
        Entry previous = pending.remove(Objects.requireNonNull(who, "who"));
        if (previous != null) {
            previous.handle().supersede();
        }
    }

    public void quit(UUID who) {
        Entry previous = pending.remove(Objects.requireNonNull(who, "who"));
        if (previous != null) {
            previous.handle().cancel();
        }
    }

    public void forget(UUID who, WarmupHandle handle) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(handle, "handle");
        Entry entry = pending.get(who);
        if (entry != null && entry.handle() == handle) {
            pending.remove(who, entry);
        }
    }

    public void clear() {
        pending.clear();
    }

    public int tracked() {
        return pending.size();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (pending.isEmpty()) {
            return;
        }
        onMove(event.getPlayer().getUniqueId(), BukkitRefs.toPosition(event.getTo()));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (pending.isEmpty()) {
            return;
        }
        quit(event.getPlayer().getUniqueId());
    }

    public void onMove(UUID who, Position to) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(to, "to");
        Entry entry = pending.get(who);
        if (entry == null || sameBlock(entry.origin(), to)) {
            return;
        }
        if (pending.remove(who, entry)) {
            entry.handle().cancel();
        }
    }

    private static boolean sameBlock(Position origin, Position to) {
        return origin.world().equals(to.world())
                && Math.floor(origin.x()) == Math.floor(to.x())
                && Math.floor(origin.y()) == Math.floor(to.y())
                && Math.floor(origin.z()) == Math.floor(to.z());
    }

    private record Entry(Position origin, WarmupHandle handle) {}
}
