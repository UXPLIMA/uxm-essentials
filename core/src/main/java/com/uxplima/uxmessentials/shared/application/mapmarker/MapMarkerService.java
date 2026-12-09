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

/**
 * The map-markers integration's pure dispatch logic: it keeps a map plugin's marker layer in step with the
 * server's warps, spawns, and (opt-in) homes. {@link #refreshAll()} re-reads every enabled source and
 * re-publishes its markers, the on-enable and on-reload path, while {@link #onEvent(DomainEvent)} reacts to
 * a single warp/home create, move or delete so an individual marker is added, moved or removed without
 * re-rendering the whole layer. A {@link SpawnChanged} reads the spawns again, since a spawn has no event of its
 * own that says where it went.
 *
 * <p>A refresh draws what its source holds now and takes off the map every marker of that kind it drew before that
 * the source no longer holds, such as a warp deleted on another server of the network. The ids drawn are kept per
 * kind for that, and every method holds this instance's lock, since a refresh and the events run off the tick on
 * different threads.
 *
 * <p>Every render decision folds {@link MapMarkerSettings#renders(MapMarkerKind)} first: a disabled master
 * switch or a kind whose toggle is off publishes nothing and reads no source, so the private-home source is
 * never touched while {@code homes} ships {@code false}. The actual map-plugin call is the
 * {@link MapMarkerPublisher}'s concern; this class stays free of any Bukkit or map-API type so it lives in
 * {@code :core} and is unit-tested against a fake publisher.
 */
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

    /** Re-read every enabled source and re-publish its markers (the on-enable / on-reload path). */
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

    /** React to a single warp/home create, move or delete, adding, moving or removing exactly that marker. */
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
            default -> {
                // Not a marker-bearing event; nothing to render.
            }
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

    /** A home's marker name namespaces the owner and slot so two players' home entries never collide. */
    private static String homeName(java.util.UUID owner, int slotIndex) {
        return owner + "/" + slotIndex;
    }
}
