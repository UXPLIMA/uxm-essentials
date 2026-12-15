package com.uxplima.uxmessentials.servertweaks.adapter.inbound.listener;

import java.time.Duration;
import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import com.uxplima.uxmessentials.servertweaks.adapter.outbound.ServerBrandSender;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ServerBrandJoinListener implements Listener {

    private static final Duration RESEND_DELAY = Duration.ofSeconds(1);

    private final boolean enabled;
    private final ServerBrandSender sender;
    private final Scheduler scheduler;

    public ServerBrandJoinListener(boolean enabled, ServerBrandSender sender, Scheduler scheduler) {
        this.enabled = enabled;
        this.sender = Objects.requireNonNull(sender, "sender");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!enabled) {
            return;
        }
        Player player = event.getPlayer();
        sender.send(player);
        PlayerRef ref = BukkitRefs.toRef(player);
        scheduler.asyncAfter(RESEND_DELAY, () -> scheduler.onEntity(ref, () -> resend(ref)));
    }

    private void resend(PlayerRef ref) {
        Player live = Bukkit.getPlayer(ref.uuid());
        if (live != null && live.isOnline()) {
            sender.send(live);
        }
    }
}
