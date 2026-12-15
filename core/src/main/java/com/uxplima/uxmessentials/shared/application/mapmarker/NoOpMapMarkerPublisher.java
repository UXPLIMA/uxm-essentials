package com.uxplima.uxmessentials.shared.application.mapmarker;

import java.util.Collection;
import java.util.Objects;

enum NoOpMapMarkerPublisher implements MapMarkerPublisher {
    INSTANCE;

    @Override
    public void publish(MapMarker marker) {
        Objects.requireNonNull(marker, "marker");
    }

    @Override
    public void publishAll(Collection<MapMarker> markers) {
        Objects.requireNonNull(markers, "markers");
    }

    @Override
    public void remove(String markerId) {
        Objects.requireNonNull(markerId, "markerId");
    }

    @Override
    public void clear() {}
}
