package com.uxplima.uxmessentials.economy.adapter.inbound.listener;

import java.time.Duration;
import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import com.uxplima.uxmessentials.economy.application.DeliverPendingCredits;
import com.uxplima.uxmessentials.economy.application.DeliverSweptItems;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PendingTransactionListener implements Listener {

    private static final Duration SETTLE_DELAY = Duration.ofMillis(500);

    private final DeliverPendingCredits credits;
    private final DeliverSweptItems sweptItems;
    private final Scheduler scheduler;

    public PendingTransactionListener(
            DeliverPendingCredits credits, DeliverSweptItems sweptItems, Scheduler scheduler) {
        this.credits = Objects.requireNonNull(credits, "credits");
        this.sweptItems = Objects.requireNonNull(sweptItems, "sweptItems");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        PlayerRef ref = BukkitRefs.toRef(event.getPlayer());
        scheduler.asyncAfter(SETTLE_DELAY, () -> {
            sweptItems.onJoin(ref);
            credits.deliver(ref);
        });
    }
}
