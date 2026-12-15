package com.uxplima.uxmessentials.messaging.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import com.uxplima.uxmessentials.messaging.application.UnreadMailNotice;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UnreadMailListener implements Listener {

    private final UnreadMailNotice notice;
    private final Scheduler scheduler;

    public UnreadMailListener(UnreadMailNotice notice, Scheduler scheduler) {
        this.notice = Objects.requireNonNull(notice, "notice");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        PlayerRef player = BukkitRefs.toRef(event.getPlayer());
        if (notice.moving(player)) {
            return;
        }
        scheduler.async(() -> notice.joined(player));
    }
}
