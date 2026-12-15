package com.uxplima.uxmessentials.shared.adapter.outbound.mapmarker;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarker;
import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarkerKind;
import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarkerSettings;
import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarkerSource;
import com.uxplima.uxmessentials.shared.domain.LocalServer;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.application.ResolveSpawn;
import com.uxplima.uxmessentials.teleport.application.port.SpawnDirectory;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class SpawnMarkerSource implements MapMarkerSource {

    private static final String MAIN_SPAWN_NAME = "main";

    private final Server server;
    private final SpawnDirectory spawns;
    private final MapMarkerSettings settings;
    private final LocalServer local;

    SpawnMarkerSource(Server server, SpawnDirectory spawns, MapMarkerSettings settings, LocalServer local) {
        this.server = Objects.requireNonNull(server, "server");
        this.spawns = Objects.requireNonNull(spawns, "spawns");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.local = Objects.requireNonNull(local, "local");
    }

    @Override
    public MapMarkerKind kind() {
        return MapMarkerKind.SPAWN;
    }

    @Override
    public List<MapMarker> currentMarkers() {
        List<MapMarker> markers = new ArrayList<>();
        ResolveSpawn.mainFor(spawns, local).ifPresent(at -> markers.add(marker(MAIN_SPAWN_NAME, at)));
        for (World world : server.getWorlds()) {
            WorldRef ref = BukkitRefs.toRef(world);
            spawns.operatorSpawn(ref).ifPresent(at -> markers.add(marker(world.getName(), at)));
        }
        return markers;
    }

    private MapMarker marker(String name, Position at) {
        return MapMarker.of(
                MapMarkerKind.SPAWN, name, settings.tooltipFor(name), at.world().name(), at.x(), at.y(), at.z());
    }
}
