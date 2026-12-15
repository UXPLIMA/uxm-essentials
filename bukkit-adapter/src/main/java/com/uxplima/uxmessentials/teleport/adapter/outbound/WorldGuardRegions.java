package com.uxplima.uxmessentials.teleport.adapter.outbound;

import java.util.Collection;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.teleport.application.port.ProtectedLand;
import com.uxplima.uxmlib.hook.region.WorldGuardReflection;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorldGuardRegions implements ProtectedLand {

    private final Server server;
    private final Logger log;
    private final AtomicBoolean warned = new AtomicBoolean();

    public WorldGuardRegions(Server server, Logger log) {
        this.server = Objects.requireNonNull(server, "server");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public boolean isProtected(Position where) {
        Objects.requireNonNull(where, "where");
        if (!WorldGuardReflection.isEnabled(server)) {
            return false;
        }
        World world = server.getWorld(where.world().uid());
        if (world == null) {
            return false;
        }
        try {
            return coversAnyRegion(new Location(world, where.x(), where.y(), where.z()));
        } catch (ReflectiveOperationException | RuntimeException failure) {
            degrade(failure);
            return false;
        }
    }

    private boolean coversAnyRegion(Location location) throws ReflectiveOperationException {
        Object applicable = WorldGuardReflection.applicableRegions(
                WorldGuardReflection.createQuery(), WorldGuardReflection.adapt(location));
        if (applicable == null) {
            return false;
        }
        Object regions = applicable.getClass().getMethod("getRegions").invoke(applicable);
        return regions instanceof Collection<?> set && !set.isEmpty();
    }

    private void degrade(Exception failure) {
        if (warned.compareAndSet(false, true)) {
            log.warn("event=rtp_worldguard_region_query_failed reason={}", failure.toString());
        }
    }
}
