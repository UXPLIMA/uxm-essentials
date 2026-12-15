package com.uxplima.uxmessentials.shared.adapter.outbound.mapmarker;

import java.util.Objects;

import org.bukkit.Server;
import org.bukkit.plugin.Plugin;

import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarkerPublisher;
import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarkerSettings;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MapMarkerPublishers {

    private static final String DYNMAP = "dynmap";
    private static final String SQUAREMAP = "squaremap";
    private static final String BLUEMAP = "BlueMap";

    private MapMarkerPublishers() {}

    public static boolean anyPresent(Server server) {
        Objects.requireNonNull(server, "server");
        return present(server, SQUAREMAP) || present(server, DYNMAP) || present(server, BLUEMAP);
    }

    public static MapMarkerPublisher discover(Server server, MapMarkerSettings settings, Logger log) {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(log, "log");
        if (present(server, SQUAREMAP)) {
            log.info("event=map_markers_backend backend=squaremap layer={}", settings.layerName());
            return new SquaremapMarkerPublisher(server, settings, log);
        }
        Plugin dynmap = server.getPluginManager().getPlugin(DYNMAP);
        if (dynmap instanceof org.dynmap.DynmapCommonAPI api) {
            log.info("event=map_markers_backend backend=dynmap layer={}", settings.layerName());
            return new DynmapMarkerPublisher(api, settings, log);
        }
        if (present(server, BLUEMAP)) {
            log.info("event=map_markers_backend backend=bluemap layer={}", settings.layerName());
            return new BlueMapMarkerPublisher(server, settings, log);
        }
        return MapMarkerPublisher.noOp();
    }

    private static boolean present(Server server, String name) {
        Plugin plugin = server.getPluginManager().getPlugin(name);
        return plugin != null && plugin.isEnabled();
    }
}
