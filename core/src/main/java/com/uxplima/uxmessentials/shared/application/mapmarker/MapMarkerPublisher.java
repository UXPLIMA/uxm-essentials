package com.uxplima.uxmessentials.shared.application.mapmarker;

import java.util.Collection;

public interface MapMarkerPublisher {

    void publish(MapMarker marker);

    void publishAll(Collection<MapMarker> markers);

    void remove(String markerId);

    void clear();

    default void whenReady(Runnable redraw) {}

    static MapMarkerPublisher noOp() {
        return NoOpMapMarkerPublisher.INSTANCE;
    }
}
