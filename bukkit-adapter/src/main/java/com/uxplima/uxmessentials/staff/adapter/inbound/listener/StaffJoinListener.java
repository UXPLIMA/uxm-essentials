package com.uxplima.uxmessentials.staff.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.staff.adapter.StaffServices;
import com.uxplima.uxmessentials.staff.application.port.StaffLoadoutRepository;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StaffJoinListener implements Listener {

    private final StaffServices services;
    private final StaffLoadoutRepository repository;
    private final Scheduler scheduler;

    public StaffJoinListener(StaffServices services, StaffLoadoutRepository repository, Scheduler scheduler) {
        this.services = Objects.requireNonNull(services, "services");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        PlayerRef who = BukkitRefs.toRef(event.getPlayer());
        if (services.store().isActive(who) || repository.load(who.uuid()).isEmpty()) {
            return;
        }
        scheduler.onEntity(who, () -> services.recover().recover(who));
    }
}
