package com.uxplima.uxmessentials.bootstrap;

import java.util.Objects;
import java.util.logging.Logger;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;

import com.uxplima.uxmessentials.bootstrap.di.WorldPhase;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorldPhaseListener implements Listener {

    private final WorldPhase phase;
    private final Logger log;

    public WorldPhaseListener(WorldPhase phase, Logger log) {
        this.phase = Objects.requireNonNull(phase, "phase");
        this.log = Objects.requireNonNull(log, "log");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onServerLoad(ServerLoadEvent event) {
        int ran = phase.runQueued();
        if (ran > 0) {
            log.info("Worlds are up; ran " + ran + " deferred startup task" + (ran == 1 ? "" : "s") + ".");
        }
    }
}
