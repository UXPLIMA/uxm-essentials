package com.uxplima.uxmessentials.custommenus.adapter.inbound.listener;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.uxmessentials.shared.adapter.inbound.window.OpenWatch;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmlib.menu.api.event.MenuOpenEvent;
import com.uxplima.uxmlib.menu.runtime.MenuHolder;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MenuOpenedListener implements Listener {

    static final String REQUEST = "uxm-open-request";

    private static final Duration CHEST_WAIT = Duration.ofMinutes(5);

    private final OpenWatch<Object> chests = new OpenWatch<>(System::nanoTime, CHEST_WAIT);
    private final OpenWatch<String> forms = new OpenWatch<>(System::nanoTime);
    private final Map<UUID, String> opening = new ConcurrentHashMap<>();

    private final Scheduler scheduler;

    public MenuOpenedListener(Scheduler scheduler) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    public Map<String, Object> expect(Player target, String menu, Runnable shown) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(menu, "menu");
        Objects.requireNonNull(shown, "shown");
        Object request = new Object();
        AtomicBoolean told = new AtomicBoolean();
        Runnable once = () -> {
            if (told.compareAndSet(false, true)) {
                shown.run();
            }
        };
        chests.expect(target.getUniqueId(), request::equals, once);
        forms.expect(target.getUniqueId(), menu::equals, once);
        return Map.of(REQUEST, request);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onOpen(InventoryOpenEvent event) {
        if (event.getInventory().getHolder(false) instanceof MenuHolder holder) {
            Object request = holder.ctx().passthrough().get(REQUEST);
            if (request != null) {
                chests.decided(event.getPlayer().getUniqueId(), request, event.isCancelled());
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onMenuOpen(MenuOpenEvent event) {
        Player viewer = event.getViewer();
        UUID id = viewer.getUniqueId();
        if (event.isCancelled()) {
            opening.remove(id);
            return;
        }
        String menu = event.getMenuId();
        opening.put(id, menu);
        scheduler.laterEntity(BukkitRefs.toRef(viewer), Duration.ZERO, () -> opening.remove(id, menu));
    }

    public void formSent(Player player) {
        UUID id = player.getUniqueId();
        String menu = opening.remove(id);
        if (menu != null) {
            forms.decided(id, menu, false);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        chests.forget(id);
        forms.forget(id);
        opening.remove(id);
    }
}
