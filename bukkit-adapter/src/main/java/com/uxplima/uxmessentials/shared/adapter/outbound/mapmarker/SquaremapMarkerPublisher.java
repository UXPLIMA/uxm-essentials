package com.uxplima.uxmessentials.shared.adapter.outbound.mapmarker;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarker;
import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarkerKind;
import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarkerPublisher;
import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarkerSettings;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;
import xyz.jpenilla.squaremap.api.BukkitAdapter;
import xyz.jpenilla.squaremap.api.Key;
import xyz.jpenilla.squaremap.api.MapWorld;
import xyz.jpenilla.squaremap.api.Point;
import xyz.jpenilla.squaremap.api.SimpleLayerProvider;
import xyz.jpenilla.squaremap.api.Squaremap;
import xyz.jpenilla.squaremap.api.marker.Icon;
import xyz.jpenilla.squaremap.api.marker.Marker;
import xyz.jpenilla.squaremap.api.marker.MarkerOptions;

@NullMarked
final class SquaremapMarkerPublisher implements MapMarkerPublisher {

    private static final int ICON_SIZE = 16;
    private static final int LAYER_PRIORITY = 5;

    private final Server server;
    private final MapMarkerSettings settings;
    private final Logger log;
    private final Key layerKey;
    private final Map<String, SimpleLayerProvider> layers = new ConcurrentHashMap<>();
    private final Set<Key> pins = ConcurrentHashMap.newKeySet();

    SquaremapMarkerPublisher(Server server, MapMarkerSettings settings, Logger log) {
        this.server = Objects.requireNonNull(server, "server");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.log = Objects.requireNonNull(log, "log");
        this.layerKey = Key.of(sanitize(settings.layerName()));
    }

    @Override
    public void publish(MapMarker marker) {
        Objects.requireNonNull(marker, "marker");
        Squaremap api = SquaremapProvider.getOrNull(log);
        if (api == null) {
            return;
        }
        SimpleLayerProvider layer = layers.computeIfAbsent(marker.world(), name -> registerLayer(api, name));
        if (layer == null) {
            return;
        }
        layer.addMarker(Key.of(sanitize(marker.id())), icon(api, marker));
    }

    @Override
    public void publishAll(Collection<MapMarker> markers) {
        Objects.requireNonNull(markers, "markers");
        markers.forEach(this::publish);
    }

    @Override
    public void remove(String markerId) {
        Objects.requireNonNull(markerId, "markerId");
        Key key = Key.of(sanitize(markerId));
        layers.values().forEach(layer -> layer.removeMarker(key));
    }

    @Override
    public void clear() {
        Squaremap api = SquaremapProvider.getOrNull(log);
        if (api == null) {
            layers.clear();
            pins.clear();
            return;
        }
        for (String world : layers.keySet()) {
            mapWorld(api, world).ifPresent(mw -> mw.layerRegistry().unregister(layerKey));
        }
        layers.clear();
        for (Key pin : pins) {
            api.iconRegistry().unregister(pin);
        }
        pins.clear();
    }

    private Icon icon(Squaremap api, MapMarker marker) {
        Key image = iconKey(marker.kind());
        ensureImage(api, image, marker.kind());
        Icon icon = Marker.icon(Point.of(marker.x(), marker.z()), image, ICON_SIZE);
        MarkerOptions options =
                MarkerOptions.builder().hoverTooltip(marker.label()).build();
        icon.markerOptions(options);
        return icon;
    }

    private Key iconKey(MapMarkerKind kind) {
        return Key.of(sanitize(settings.iconFor(kind)));
    }

    private synchronized void ensureImage(Squaremap api, Key image, MapMarkerKind kind) {
        if (api.iconRegistry().hasEntry(image)) {
            return;
        }
        api.iconRegistry().register(image, pin(colourOf(kind)));
        pins.add(image);
        log.info("event=squaremap_icon_drawn icon={} kind={}", image.getKey(), kind.name());
    }

    private static Color colourOf(MapMarkerKind kind) {
        return switch (kind) {
            case WARP -> new Color(0x8E44AD);
            case SPAWN -> new Color(0x27AE60);
            case HOME -> new Color(0xE67E22);
        };
    }

    private static BufferedImage pin(Color fill) {
        BufferedImage image = new BufferedImage(ICON_SIZE, ICON_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill);
            g.fillOval(1, 1, ICON_SIZE - 2, ICON_SIZE - 2);
            g.setColor(fill.darker().darker());
            g.setStroke(new BasicStroke(1.5f));
            g.drawOval(1, 1, ICON_SIZE - 3, ICON_SIZE - 3);
            g.setColor(Color.WHITE);
            g.fillOval(5, 5, ICON_SIZE - 10, ICON_SIZE - 10);
        } finally {
            g.dispose();
        }
        return image;
    }

    private @org.jspecify.annotations.Nullable SimpleLayerProvider registerLayer(Squaremap api, String worldName) {
        var mapWorld = mapWorld(api, worldName);
        if (mapWorld.isEmpty()) {
            return null;
        }
        SimpleLayerProvider provider = SimpleLayerProvider.builder(settings.layerName())
                .showControls(true)
                .layerPriority(LAYER_PRIORITY)
                .build();
        mapWorld.get().layerRegistry().register(layerKey, provider);
        return provider;
    }

    private java.util.Optional<MapWorld> mapWorld(Squaremap api, String worldName) {
        World world = server.getWorld(worldName);
        if (world == null) {
            return java.util.Optional.empty();
        }
        return api.getWorldIfEnabled(BukkitAdapter.worldIdentifier(world));
    }

    private static String sanitize(String raw) {
        return raw.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
