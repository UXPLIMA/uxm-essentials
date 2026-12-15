package com.uxplima.uxmessentials.bootstrap.di;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.bukkit.Server;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorldPhase {

    private final Server server;
    private final Logger log;

    private final List<Deferred> queued = new ArrayList<>();

    private boolean worldsLoaded;

    public WorldPhase(Server server, Logger log) {
        this.server = Objects.requireNonNull(server, "server");
        this.log = Objects.requireNonNull(log, "log");
    }

    public void run(String what, Runnable task) {
        Objects.requireNonNull(what, "what");
        Objects.requireNonNull(task, "task");
        boolean noWorlds = server.getWorlds().isEmpty();
        synchronized (this) {
            if (!worldsLoaded && noWorlds) {
                queued.add(new Deferred(what, task));
                return;
            }
            worldsLoaded = true;
        }
        execute(new Deferred(what, task));
    }

    public int runQueued() {
        List<Deferred> pending;
        synchronized (this) {
            worldsLoaded = true;
            if (queued.isEmpty()) {
                return 0;
            }
            pending = List.copyOf(queued);
            queued.clear();
        }
        pending.forEach(this::execute);
        return pending.size();
    }

    public synchronized int pending() {
        return queued.size();
    }

    private void execute(Deferred deferred) {
        try {
            deferred.task().run();
        } catch (RuntimeException failure) {
            log.log(Level.SEVERE, "deferred startup work failed: " + deferred.what(), failure);
        }
    }

    private record Deferred(String what, Runnable task) {}
}
