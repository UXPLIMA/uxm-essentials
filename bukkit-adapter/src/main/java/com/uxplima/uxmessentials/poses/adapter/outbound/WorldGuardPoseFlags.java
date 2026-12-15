package com.uxplima.uxmessentials.poses.adapter.outbound;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.uxmessentials.poses.application.port.PoseRegionFlags;
import com.uxplima.uxmessentials.poses.domain.PoseType;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmlib.hook.region.WorldGuardReflection;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorldGuardPoseFlags implements PoseRegionFlags {

    static final List<String> FLAG_NAMES = List.of("sit", "playersit", "pose", "crawl");

    private final Server server;
    private final Logger log;
    private final AtomicBoolean warned = new AtomicBoolean();

    public WorldGuardPoseFlags(Server server, Logger log) {
        this.server = Objects.requireNonNull(server, "server");
        this.log = Objects.requireNonNull(log, "log");
    }

    static String flagName(PoseType type) {
        return switch (type) {
            case SIT -> "sit";
            case PLAYER_SIT -> "playersit";
            case LAY, BELLYFLOP, SPIN -> "pose";
            case CRAWL -> "crawl";
        };
    }

    @Override
    public boolean deniesPose(Position where, PoseType type) {
        Objects.requireNonNull(where, "where");
        Objects.requireNonNull(type, "type");
        if (!WorldGuardReflection.isEnabled(server)) {
            return false;
        }
        World world = server.getWorld(where.world().uid());
        if (world == null) {
            return false;
        }
        try {
            return WorldGuardReflection.queryDeny(new Location(world, where.x(), where.y(), where.z()), flagName(type));
        } catch (ReflectiveOperationException | RuntimeException failure) {
            degrade(failure);
            return false;
        }
    }

    private void degrade(Exception failure) {
        if (warned.compareAndSet(false, true)) {
            log.warn("event=poses_worldguard_flag_query_failed reason={}", failure.toString());
        }
    }
}
