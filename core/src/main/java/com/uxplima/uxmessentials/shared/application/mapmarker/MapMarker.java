package com.uxplima.uxmessentials.shared.application.mapmarker;

import java.util.Objects;

public record MapMarker(String id, MapMarkerKind kind, String label, String world, double x, double y, double z) {

    public MapMarker {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(world, "world");
        if (id.isBlank()) {
            throw new IllegalArgumentException("marker id must not be blank");
        }
        requireFinite(x, "x");
        requireFinite(y, "y");
        requireFinite(z, "z");
    }

    public static MapMarker of(
            MapMarkerKind kind, String name, String label, String world, double x, double y, double z) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(name, "name");
        return new MapMarker(idFor(kind, name), kind, label, world, x, y, z);
    }

    public static String idFor(MapMarkerKind kind, String name) {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(name, "name");
        return kind.name().toLowerCase(java.util.Locale.ROOT) + ':' + name;
    }

    private static void requireFinite(double value, String field) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(field + " must be finite");
        }
    }
}
