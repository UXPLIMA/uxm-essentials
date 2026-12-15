package com.uxplima.uxmessentials.vanish.adapter.inbound.listener;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;

import com.uxplima.uxmessentials.shared.adapter.inbound.window.WindowShown;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.vanish.application.port.VanishStore;
import com.uxplima.uxmessentials.vanish.domain.VanishContainers;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VanishSilentContainerListener implements Listener {

    private final VanishStore store;
    private final Scheduler scheduler;
    private final Server server;
    private final boolean silentChests;
    private final ConcurrentHashMap<UUID, Mirror> mirrors = new ConcurrentHashMap<>();

    public VanishSilentContainerListener(VanishStore store, Scheduler scheduler, Server server, boolean silentChests) {
        this.store = Objects.requireNonNull(store, "store");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.server = Objects.requireNonNull(server, "server");
        this.silentChests = silentChests;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        if (!silentChests || !(event.getPlayer() instanceof Player player)) {
            return;
        }
        UUID who = player.getUniqueId();
        Inventory original = event.getInventory();
        Mirror active = mirrors.get(who);
        if (active != null && active.copy() == original) {
            return;
        }
        if (!store.isVanished(who)
                || !VanishContainers.broadcastsOpen(original.getType().name())) {
            return;
        }
        if (original.getLocation() == null) {
            return;
        }
        Inventory copy = Bukkit.createInventory(null, original.getSize());
        copy.setContents(original.getContents());
        mirrors.put(who, new Mirror(original, copy));
        event.setCancelled(true);
        scheduler.onEntity(BukkitRefs.toRef(player), () -> reopen(who, copy));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        Mirror active = mirrors.get(player.getUniqueId());
        if (active != null && active.copy() == event.getInventory()) {
            active.source().setContents(active.copy().getContents());
            mirrors.remove(player.getUniqueId());
        }
    }

    private void reopen(UUID who, Inventory copy) {
        Player player = server.getPlayer(who);
        if (player != null && player.isOnline()) {
            player.openInventory(copy);
            if (!WindowShown.showing(player, copy)) {
                mirrors.computeIfPresent(who, (uuid, mirror) -> mirror.copy() == copy ? null : mirror);
            }
        } else {
            mirrors.remove(who);
        }
    }

    private record Mirror(Inventory source, Inventory copy) {
        Mirror {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(copy, "copy");
        }
    }
}
