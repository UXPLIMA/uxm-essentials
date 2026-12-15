package com.uxplima.uxmessentials.ranks.adapter.outbound;

import java.time.Duration;
import java.util.Objects;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.ranks.application.RanksConfig.AutorankSettings;
import com.uxplima.uxmessentials.ranks.application.Rankup;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AutorankScan {

    private final Server server;
    private final Scheduler scheduler;
    private final Rankup rankup;
    private final AutorankSettings settings;
    private final Logger log;

    public AutorankScan(Server server, Scheduler scheduler, Rankup rankup, AutorankSettings settings, Logger log) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.rankup = Objects.requireNonNull(rankup, "rankup");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.log = Objects.requireNonNull(log, "log");
    }

    public AutoCloseable start() {
        if (!settings.enabled()) {
            return () -> {};
        }
        Duration period = settings.interval();
        return scheduler.repeatGlobal(this::tick, period, period);
    }

    public void tick() {
        for (Player player : server.getOnlinePlayers()) {
            PlayerRef who = BukkitRefs.toRef(player);
            scheduler.onEntity(who, () -> promote(who));
        }
    }

    private void promote(PlayerRef who) {
        try {
            var unused = rankup.rankUp(who, settings.chargeCost());
        } catch (RuntimeException failure) {
            log.error("autorank promotion failed for player " + who.uuid(), failure);
        }
    }
}
