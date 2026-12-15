package com.uxplima.uxmessentials.shared.application.mapmarker;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;

public record MapMarkerSettings(
        boolean enabled,
        boolean warps,
        boolean spawns,
        boolean homes,
        String layerName,
        String warpIcon,
        String spawnIcon,
        String homeIcon,
        String tooltip) {

    private static final String ENABLED_PATH = "map-markers.enabled";
    private static final String WARPS_PATH = "map-markers.warps";
    private static final String SPAWNS_PATH = "map-markers.spawns";
    private static final String HOMES_PATH = "map-markers.homes";
    private static final String LAYER_PATH = "map-markers.layer-name";
    private static final String WARP_ICON_PATH = "map-markers.warp-icon";
    private static final String SPAWN_ICON_PATH = "map-markers.spawn-icon";
    private static final String HOME_ICON_PATH = "map-markers.home-icon";
    private static final String TOOLTIP_PATH = "map-markers.tooltip";

    private static final String NAME_TOKEN = "<name>";

    private static final String DEFAULT_LAYER = "uxmEssentials";
    private static final String DEFAULT_WARP_ICON = "portal";
    private static final String DEFAULT_SPAWN_ICON = "world";
    private static final String DEFAULT_HOME_ICON = "house";
    private static final String DEFAULT_TOOLTIP = NAME_TOKEN;

    public MapMarkerSettings {
        Objects.requireNonNull(layerName, "layerName");
        Objects.requireNonNull(warpIcon, "warpIcon");
        Objects.requireNonNull(spawnIcon, "spawnIcon");
        Objects.requireNonNull(homeIcon, "homeIcon");
        Objects.requireNonNull(tooltip, "tooltip");
    }

    public static MapMarkerSettings from(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        return new MapMarkerSettings(
                config.getBoolean(ENABLED_PATH, true),
                config.getBoolean(WARPS_PATH, true),
                config.getBoolean(SPAWNS_PATH, true),
                config.getBoolean(HOMES_PATH, false),
                config.getString(LAYER_PATH, DEFAULT_LAYER),
                config.getString(WARP_ICON_PATH, DEFAULT_WARP_ICON),
                config.getString(SPAWN_ICON_PATH, DEFAULT_SPAWN_ICON),
                config.getString(HOME_ICON_PATH, DEFAULT_HOME_ICON),
                config.getString(TOOLTIP_PATH, DEFAULT_TOOLTIP));
    }

    public boolean renders(MapMarkerKind kind) {
        Objects.requireNonNull(kind, "kind");
        if (!enabled) {
            return false;
        }
        return switch (kind) {
            case WARP -> warps;
            case SPAWN -> spawns;
            case HOME -> homes;
        };
    }

    public String iconFor(MapMarkerKind kind) {
        Objects.requireNonNull(kind, "kind");
        return switch (kind) {
            case WARP -> warpIcon;
            case SPAWN -> spawnIcon;
            case HOME -> homeIcon;
        };
    }

    public String tooltipFor(String name) {
        Objects.requireNonNull(name, "name");
        return tooltip.replace(NAME_TOKEN, name);
    }
}
