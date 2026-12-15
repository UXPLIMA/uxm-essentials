package com.uxplima.uxmessentials.shared.adapter.outbound.mapmarker;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarker;
import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarkerPublisher;
import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarkerSettings;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class BlueMapMarkerPublisher implements MapMarkerPublisher {

    private static final String API_CLASS = "de.bluecolored.bluemap.api.BlueMapAPI";
    private static final String MARKER_SET_CLASS = "de.bluecolored.bluemap.api.markers.MarkerSet";
    private static final String POI_MARKER_CLASS = "de.bluecolored.bluemap.api.markers.POIMarker";

    private static final String SET_KEY = "uxmessentials";

    private final Server server;
    private final MapMarkerSettings settings;
    private final Logger log;

    private final Map<String, Object> setsByWorld = new ConcurrentHashMap<>();

    private @Nullable Method getInstance;
    private @Nullable Method getWorld;
    private @Nullable Method getMaps;
    private @Nullable Method getMarkerSets;
    private @Nullable Method getMarkers;
    private boolean unavailableLogged;
    private @Nullable Consumer<Object> enableListener;

    BlueMapMarkerPublisher(Server server, MapMarkerSettings settings, Logger log) {
        this.server = Objects.requireNonNull(server, "server");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public void publish(MapMarker marker) {
        Objects.requireNonNull(marker, "marker");
        try {
            Object set = setFor(marker.world());
            if (set == null) {
                return;
            }
            markersOf(set).put(marker.id(), poiMarker(marker));
        } catch (Throwable failure) {
            degrade("publish", failure);
        }
    }

    @Override
    public void publishAll(Collection<MapMarker> markers) {
        Objects.requireNonNull(markers, "markers");
        markers.forEach(this::publish);
    }

    @Override
    public void remove(String markerId) {
        Objects.requireNonNull(markerId, "markerId");
        try {
            for (Object set : setsByWorld.values()) {
                markersOf(set).remove(markerId);
            }
        } catch (Throwable failure) {
            degrade("remove", failure);
        }
    }

    @Override
    public void whenReady(Runnable redraw) {
        Objects.requireNonNull(redraw, "redraw");
        Consumer<Object> listener = enabled -> {
            setsByWorld.clear();
            redraw.run();
        };
        try {
            Class.forName(API_CLASS).getMethod("onEnable", Consumer.class).invoke(null, listener);
            enableListener = listener;
        } catch (Throwable failure) {
            degrade("subscribe", failure);
        }
    }

    @Override
    public void clear() {
        Consumer<Object> listener = enableListener;
        if (listener != null) {
            enableListener = null;
            try {
                Class.forName(API_CLASS)
                        .getMethod("unregisterListener", Consumer.class)
                        .invoke(null, listener);
            } catch (Throwable failure) {
                degrade("unsubscribe", failure);
            }
        }
        try {
            for (Map.Entry<String, Object> entry : setsByWorld.entrySet()) {
                markersOf(entry.getValue()).clear();
                forEachMap(entry.getKey(), map -> markerSetsOf(map).remove(SET_KEY));
            }
        } catch (Throwable failure) {
            degrade("clear", failure);
        } finally {
            setsByWorld.clear();
        }
    }

    private @Nullable Object setFor(String worldName) throws ReflectiveOperationException {
        Object existing = setsByWorld.get(worldName);
        if (existing != null) {
            return existing;
        }
        Object api = api();
        if (api == null) {
            return null;
        }
        World world = server.getWorld(worldName);
        if (world == null) {
            return null;
        }
        Object created = newMarkerSet();
        boolean registered = forEachMap(worldName, map -> markerSetsOf(map).put(SET_KEY, created));
        if (!registered) {
            return null;
        }
        setsByWorld.put(worldName, created);
        return created;
    }

    private boolean forEachMap(String worldName, MapAction action) throws ReflectiveOperationException {
        Object api = api();
        World world = server.getWorld(worldName);
        if (api == null || world == null) {
            return false;
        }
        Object blueMapWorld = unwrap(getWorld(api).invoke(api, world));
        if (blueMapWorld == null) {
            return false;
        }
        boolean visited = false;
        for (Object map : (Collection<?>) getMaps(blueMapWorld).invoke(blueMapWorld)) {
            action.apply(map);
            visited = true;
        }
        return visited;
    }

    private Object newMarkerSet() throws ReflectiveOperationException {
        Object builder = Class.forName(MARKER_SET_CLASS).getMethod("builder").invoke(null);
        Object labelled = builder.getClass().getMethod("label", String.class).invoke(builder, settings.layerName());
        return labelled.getClass().getMethod("build").invoke(labelled);
    }

    private Object poiMarker(MapMarker marker) throws ReflectiveOperationException {
        Object builder = Class.forName(POI_MARKER_CLASS).getMethod("builder").invoke(null);
        Object labelled = builder.getClass().getMethod("label", String.class).invoke(builder, marker.label());
        Object placed = labelled.getClass()
                .getMethod("position", double.class, double.class, double.class)
                .invoke(labelled, marker.x(), marker.y(), marker.z());
        return placed.getClass().getMethod("build").invoke(placed);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asStringMap(Object raw) {
        return (Map<String, Object>) raw;
    }

    private Map<String, Object> markersOf(Object markerSet) throws ReflectiveOperationException {
        if (getMarkers == null) {
            getMarkers = markerSet.getClass().getMethod("getMarkers");
        }
        return asStringMap(getMarkers.invoke(markerSet));
    }

    private Map<String, Object> markerSetsOf(Object blueMapMap) throws ReflectiveOperationException {
        if (getMarkerSets == null) {
            getMarkerSets = blueMapMap.getClass().getMethod("getMarkerSets");
        }
        return asStringMap(getMarkerSets.invoke(blueMapMap));
    }

    private Method getWorld(Object api) throws ReflectiveOperationException {
        if (getWorld == null) {
            getWorld = api.getClass().getMethod("getWorld", Object.class);
        }
        return getWorld;
    }

    private Method getMaps(Object blueMapWorld) throws ReflectiveOperationException {
        if (getMaps == null) {
            getMaps = blueMapWorld.getClass().getMethod("getMaps");
        }
        return getMaps;
    }

    private @Nullable Object api() throws ReflectiveOperationException {
        if (getInstance == null) {
            getInstance = Class.forName(API_CLASS).getMethod("getInstance");
        }
        return unwrap(getInstance.invoke(null));
    }

    private static @Nullable Object unwrap(@Nullable Object maybeOptional) {
        if (maybeOptional instanceof Optional<?> optional) {
            return optional.orElse(null);
        }
        return maybeOptional;
    }

    private void degrade(String operation, Throwable cause) {
        if (!unavailableLogged) {
            unavailableLogged = true;
            log.warn("event=map_marker_failed backend=bluemap operation={} reason={}", operation, cause);
        }
    }

    @FunctionalInterface
    private interface MapAction {
        void apply(Object blueMapMap) throws ReflectiveOperationException;
    }
}
