package com.uxplima.uxmessentials.shared.application.mapmarker;

import static com.uxplima.uxmessentials.testing.Fixtures.SAM;
import static com.uxplima.uxmessentials.testing.Fixtures.WORLD;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.warps.domain.WarpName;
import com.uxplima.uxmessentials.warps.domain.event.WarpCreated;
import com.uxplima.uxmessentials.warps.domain.event.WarpDeleted;
import com.uxplima.uxmessentials.warps.domain.event.WarpMoved;
import org.junit.jupiter.api.Test;

/** What a web map shows as warps are drawn, created, moved and deleted. */
class MapMarkerServiceTest {

    private static final WarpName MARKET = WarpName.of("market");
    private static final MapMarkerSettings ALL_ON =
            new MapMarkerSettings(true, true, true, false, "Travel Points", "portal", "world", "house", "<name>");
    private static final MapMarkerSettings WARPS_OFF =
            new MapMarkerSettings(true, false, true, false, "Travel Points", "portal", "world", "house", "<name>");

    private final WebMap map = new WebMap();

    @Test
    void aRefreshDrawsEveryWarpItsSourceHolds() {
        MapMarkerService service = new MapMarkerService(
                map, ALL_ON, List.of(warps(marker("market", 10, 64, 20), marker("arena", -5, 64, 7))));

        service.refreshAll();

        assertThat(map.shown()).containsOnlyKeys("warp:arena", "warp:market");
    }

    @Test
    void aRefreshDrawsTheSameWarpsAgainWithoutDoublingThem() {
        MapMarkerService service = new MapMarkerService(map, ALL_ON, List.of(warps(marker("market", 10, 64, 20))));

        service.refreshAll();
        service.refreshAll();

        assertThat(map.shown()).containsOnlyKeys("warp:market");
    }

    @Test
    void aCreatedWarpGetsAMarkerWhereItPoints() {
        MapMarkerService service = new MapMarkerService(map, ALL_ON, List.of());

        service.onEvent(new WarpCreated(MARKET, SAM, Position.of(WORLD, 10, 64, 20)));

        assertThat(map.shown().get("warp:market")).isEqualTo(marker("market", 10, 64, 20));
    }

    @Test
    void aMovedWarpTakesItsMarkerAlong() {
        MapMarkerService service = new MapMarkerService(map, ALL_ON, List.of());
        service.onEvent(new WarpCreated(MARKET, SAM, Position.of(WORLD, 10, 64, 20)));

        service.onEvent(new WarpMoved(MARKET, SAM, Position.of(WORLD, 300, 70, -40)));

        assertThat(map.shown()).containsOnlyKeys("warp:market");
        assertThat(map.shown().get("warp:market")).isEqualTo(marker("market", 300, 70, -40));
    }

    @Test
    void aMovedWarpThatHadNoMarkerGetsOne() {
        MapMarkerService service = new MapMarkerService(map, ALL_ON, List.of());

        service.onEvent(new WarpMoved(MARKET, SAM, Position.of(WORLD, 300, 70, -40)));

        assertThat(map.shown().get("warp:market")).isEqualTo(marker("market", 300, 70, -40));
    }

    @Test
    void aDeletedWarpLeavesTheMap() {
        MapMarkerService service = new MapMarkerService(map, ALL_ON, List.of());
        service.onEvent(new WarpCreated(MARKET, SAM, Position.of(WORLD, 10, 64, 20)));

        service.onEvent(new WarpDeleted(MARKET, SAM));

        assertThat(map.shown()).isEmpty();
    }

    @Test
    void withWarpsTurnedOffNeitherAMoveNorARefreshDrawsOne() {
        MapMarkerService service = new MapMarkerService(map, WARPS_OFF, List.of(warps(marker("market", 10, 64, 20))));

        service.refreshAll();
        service.onEvent(new WarpMoved(MARKET, SAM, Position.of(WORLD, 300, 70, -40)));

        assertThat(map.shown()).isEmpty();
    }

    private static MapMarker marker(String name, double x, double y, double z) {
        return MapMarker.of(MapMarkerKind.WARP, name, name, WORLD.name(), x, y, z);
    }

    private static MapMarkerSource warps(MapMarker... markers) {
        return new MapMarkerSource() {
            @Override
            public MapMarkerKind kind() {
                return MapMarkerKind.WARP;
            }

            @Override
            public List<MapMarker> currentMarkers() {
                return List.of(markers);
            }
        };
    }

    /** A web map: the markers it shows, by id, each replaced when published again. */
    private static final class WebMap implements MapMarkerPublisher {

        private final Map<String, MapMarker> shown = new TreeMap<>();

        @Override
        public void publish(MapMarker marker) {
            shown.put(marker.id(), marker);
        }

        @Override
        public void publishAll(Collection<MapMarker> markers) {
            markers.forEach(this::publish);
        }

        @Override
        public void remove(String markerId) {
            shown.remove(markerId);
        }

        @Override
        public void clear() {
            shown.clear();
        }

        Map<String, MapMarker> shown() {
            return Map.copyOf(shown);
        }
    }
}
