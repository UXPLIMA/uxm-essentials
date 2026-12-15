package com.uxplima.uxmessentials.shared.application.mapmarker;

import java.util.List;

public interface MapMarkerSource {

    MapMarkerKind kind();

    List<MapMarker> currentMarkers();
}
