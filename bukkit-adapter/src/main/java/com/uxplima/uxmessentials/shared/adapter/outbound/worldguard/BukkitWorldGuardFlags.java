package com.uxplima.uxmessentials.shared.adapter.outbound.worldguard;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.WorldGuardFlags;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmlib.hook.region.WorldGuardReflection;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitWorldGuardFlags implements WorldGuardFlags {

    private final Server server;
    private final Logger log;
    private final AtomicBoolean warned = new AtomicBoolean();

    public BukkitWorldGuardFlags(Server server, Logger log) {
        this.server = Objects.requireNonNull(server, "server");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public boolean supported() {
        return WorldGuardReflection.isEnabled(server);
    }

    @Override
    public boolean deniesFlag(String flagName, Position where) {
        Objects.requireNonNull(flagName, "flagName");
        Objects.requireNonNull(where, "where");
        if (!supported()) {
            return false;
        }
        World world = server.getWorld(where.world().uid());
        if (world == null) {
            return false;
        }
        try {
            return WorldGuardReflection.queryDeny(new Location(world, where.x(), where.y(), where.z()), flagName);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            degrade(failure);
            return false;
        }
    }

    static boolean isDeny(@Nullable Object state) {
        return WorldGuardReflection.isDeny(state);
    }

    private void degrade(Throwable failure) {
        if (warned.compareAndSet(false, true)) {
            log.warn("event=worldguard_flag_query_failed reason={}", failure.toString());
        }
    }
}
