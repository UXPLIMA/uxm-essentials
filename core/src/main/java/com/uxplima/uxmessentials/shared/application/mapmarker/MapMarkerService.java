package com.uxplima.uxmessentials.shared.application.mapmarker;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.uxplima.uxmessentials.homes.domain.event.HomeCreated;
import com.uxplima.uxmessentials.homes.domain.event.HomeDeleted;
import com.uxplima.uxmessentials.shared.domain.DomainEvent;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.teleport.domain.event.SpawnChanged;
import com.uxplima.uxmessentials.warps.domain.event.WarpCreated;
import com.uxplima.uxmessentials.warps.domain.event.WarpDeleted;
import com.uxplima.uxmessentials.warps.domain.event.WarpMoved;

public final class MapMarkerService {

    private final MapMarkerPublisher publisher;
    private final MapMarkerSettings settings;
    private final List<MapMarkerSource> sources;
    private final Map<MapMarkerKind, Set<String>> drawn = new EnumMap<>(MapMarkerKind.class);

    public MapMarkerService(MapMarkerPublisher publisher, MapMarkerSettings settings, List<MapMarkerSource> sources) {
        this.publisher = Objects.requireNonNull(publisher, "publisher");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.sources = List.copyOf(Objects.requireNonNull(sources, "sources"));
    }

    public synchronized void refreshAll() {
        for (MapMarkerSource source : sources) {
            refresh(source);
        }
    }

    private void refresh(MapMarkerSource source) {
        MapMarkerKind kind = source.kind();
        if (!settings.renders(kind)) {
            return;
        }
        List<MapMarker> now = source.currentMarkers();
        publisher.publishAll(now);
        Set<String> ids = new HashSet<>();
        now.forEach(marker -> ids.add(marker.id()));
        for (String before : drawnOf(kind)) {
            if (!ids.contains(before)) {
                publisher.remove(before);
            }
        }
        drawn.put(kind, ids);
    }

    private Set<String> drawnOf(MapMarkerKind kind) {
        return drawn.computeIfAbsent(kind, ignored -> new HashSet<>());
    }

    public synchronized void onEvent(DomainEvent event) {
        Objects.requireNonNull(event, "event");
        switch (event) {
            case WarpCreated created -> publishWarp(created.name().value(), created.location());
            case WarpMoved moved -> publishWarp(moved.name().value(), moved.location());
            case WarpDeleted deleted ->
                remove(MapMarkerKind.WARP, deleted.name().value());
            case HomeCreated created -> publishHome(created);
            case HomeDeleted deleted ->
                remove(
                        MapMarkerKind.HOME,
                        homeName(deleted.owner().uuid(), deleted.slot().index()));
            case SpawnChanged changed -> refreshSpawns();
            default -> {}
        }
    }

    private void publishWarp(String name, Position at) {
        if (!settings.renders(MapMarkerKind.WARP)) {
            return;
        }
        MapMarker warp = marker(MapMarkerKind.WARP, name, at);
        publisher.publish(warp);
        drawnOf(MapMarkerKind.WARP).add(warp.id());
    }

    private void refreshSpawns() {
        for (MapMarkerSource source : sources) {
            if (source.kind() == MapMarkerKind.SPAWN) {
                refresh(source);
            }
        }
    }

    private void publishHome(HomeCreated created) {
        if (!settings.renders(MapMarkerKind.HOME)) {
            return;
        }
        String name = homeName(created.owner().uuid(), created.slot().index());
        publisher.publish(marker(MapMarkerKind.HOME, name, created.location()));
    }

    private void remove(MapMarkerKind kind, String name) {
        if (!settings.renders(kind)) {
            return;
        }
        String id = MapMarker.idFor(kind, name);
        publisher.remove(id);
        drawnOf(kind).remove(id);
    }

    private MapMarker marker(MapMarkerKind kind, String name, Position at) {
        return MapMarker.of(kind, name, settings.tooltipFor(name), at.world().name(), at.x(), at.y(), at.z());
    }

    private static String homeName(java.util.UUID owner, int slotIndex) {
        return owner + "/" + slotIndex;
    }
}
