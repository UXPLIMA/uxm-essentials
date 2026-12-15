package com.uxplima.uxmessentials.villagers.adapter.outbound;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Villager;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.villagers.domain.RestockPolicy;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VillagerRestockSweep {

    private final Server server;
    private final Scheduler scheduler;
    private final PdcVillagerFlags flags;
    private final RestockPolicy policy;
    private final Duration interval;
    private final Clock clock;
    private final boolean enabled;

    public VillagerRestockSweep(
            Server server,
            Scheduler scheduler,
            PdcVillagerFlags flags,
            RestockPolicy policy,
            Duration interval,
            Clock clock,
            boolean enabled) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.flags = Objects.requireNonNull(flags, "flags");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.interval = Objects.requireNonNull(interval, "interval");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.enabled = enabled;
    }

    public AutoCloseable start() {
        if (!enabled) {
            return () -> {};
        }
        return scheduler.repeatGlobal(this::tick, interval, interval);
    }

    public void tick() {
        Instant now = clock.instant();
        for (World world : server.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity instanceof Villager villager) {
                    Position position = BukkitRefs.toPosition(villager.getLocation());
                    scheduler.onRegion(position, () -> restockIfDue(villager, now));
                }
            }
        }
    }

    private void restockIfDue(Villager villager, Instant now) {
        if (!villager.isValid()) {
            return;
        }
        if (policy.restockDue(flags.lastRestock(villager), now)) {
            VillagerTrades.restockAll(villager);
            flags.stampRestock(villager, now);
        }
    }
}
