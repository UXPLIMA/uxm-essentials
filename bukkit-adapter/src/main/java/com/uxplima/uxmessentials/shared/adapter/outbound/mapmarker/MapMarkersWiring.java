package com.uxplima.uxmessentials.shared.adapter.outbound.mapmarker;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import org.bukkit.Server;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.persistence.teleport.SpawnDirectories;
import com.uxplima.uxmessentials.persistence.warps.WarpRepositories;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.NetworkConfig;
import com.uxplima.uxmessentials.shared.adapter.outbound.event.InProcessDomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarkerPublisher;
import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarkerService;
import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarkerSettings;
import com.uxplima.uxmessentials.shared.application.mapmarker.MapMarkerSource;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.DomainEvent;
import com.uxplima.uxmessentials.shared.domain.LocalServer;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MapMarkersWiring {

    private MapMarkersWiring() {}

    public static Markers wire(
            Server server,
            ConfigStore config,
            Persistence persistence,
            Scheduler scheduler,
            InProcessDomainEventPublisher events,
            Consumer<Runnable> whenWorldsUp,
            Logger log) {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(events, "events");
        Objects.requireNonNull(whenWorldsUp, "whenWorldsUp");
        Objects.requireNonNull(log, "log");

        MapMarkerSettings settings = MapMarkerSettings.from(config);
        if (!settings.enabled() || !MapMarkerPublishers.anyPresent(server)) {
            return Markers.inert();
        }
        LocalServer local = NetworkConfig.from(config).localServer();
        return start(server, persistence, scheduler, events, whenWorldsUp, log, settings, local);
    }

    private static Markers start(
            Server server,
            Persistence persistence,
            Scheduler scheduler,
            InProcessDomainEventPublisher events,
            Consumer<Runnable> whenWorldsUp,
            Logger log,
            MapMarkerSettings settings,
            LocalServer local) {
        MapMarkerPublisher publisher = MapMarkerPublishers.discover(server, settings, log);
        MapMarkerService service =
                new MapMarkerService(publisher, settings, sources(server, persistence, settings, local));
        Consumer<DomainEvent> subscriber = event -> scheduler.async(() -> service.onEvent(event));
        events.subscribe(subscriber);
        Runnable redraw = () -> scheduler.async(service::refreshAll);
        whenWorldsUp.accept(redraw);
        publisher.whenReady(redraw);
        log.info("event=map_markers_wired layer={}", settings.layerName());
        return new Markers(redraw, () -> {
            events.unsubscribe(subscriber);
            publisher.clear();
        });
    }

    private static List<MapMarkerSource> sources(
            Server server, Persistence persistence, MapMarkerSettings settings, LocalServer local) {
        return List.of(
                new WarpMarkerSource(WarpRepositories.uncached(persistence), settings),
                new SpawnMarkerSource(server, SpawnDirectories.jooq(persistence), settings, local));
    }

    public record Markers(Runnable redraw, Runnable stop) {
        public Markers {
            Objects.requireNonNull(redraw, "redraw");
            Objects.requireNonNull(stop, "stop");
        }

        static Markers inert() {
            return new Markers(() -> {}, () -> {});
        }
    }
}
