package com.uxplima.uxmessentials.shared.adapter.inbound.window;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmlib.gui.StorageGui;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WindowShown {

    static final Duration DEFERRAL = Duration.ofMillis(150);

    private WindowShown() {}

    public static void open(StorageGui gui, Player player, Scheduler scheduler, WindowOutcome outcome) {
        Objects.requireNonNull(gui, "gui");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(outcome, "outcome");
        PlayerRef ref = BukkitRefs.toRef(player);
        gui.onOpen(event -> {
            if (!event.getPlayer().getUniqueId().equals(player.getUniqueId())) {
                return;
            }
            if (!outcome.mayOpen()) {
                event.setCancelled(true);
            }
            scheduler.laterEntity(ref, Duration.ZERO, () -> {
                if (showing(player, gui.getInventory()) && !outcome.shown()) {
                    player.closeInventory();
                }
            });
        });
        boolean deferred = player.isSleeping();
        gui.open(player);
        if (!outcome.asked(deferred, showing(player, gui.getInventory()))) {
            player.closeInventory();
        }
        if (deferred) {
            scheduler.laterEntity(ref, DEFERRAL, () -> {
                if (!outcome.settle(showing(player, gui.getInventory()))) {
                    player.closeInventory();
                }
            });
        }
    }

    public static void confirm(StorageGui gui, Player player, Scheduler scheduler, Runnable shown) {
        Objects.requireNonNull(gui, "gui");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(shown, "shown");
        AtomicBoolean told = new AtomicBoolean();
        gui.onOpen(event -> {
            if (!event.getPlayer().getUniqueId().equals(player.getUniqueId())) {
                return;
            }
            scheduler.laterEntity(BukkitRefs.toRef(player), Duration.ZERO, () -> {
                if (showing(player, gui.getInventory()) && told.compareAndSet(false, true)) {
                    shown.run();
                }
            });
        });
    }

    public static boolean showing(Player player, Inventory window) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(window, "window");
        return player.getOpenInventory().getTopInventory().equals(window);
    }
}
