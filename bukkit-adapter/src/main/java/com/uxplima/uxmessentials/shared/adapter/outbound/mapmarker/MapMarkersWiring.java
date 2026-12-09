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

/**
 * Wires the map-plugin marker integration: a cross-cutting feature owned by no single context (it spans the
 * server's warps and spawns), so it is wired here in the bootstrap surface rather than as a {@code
 * FeatureModule}. It does nothing when {@code map-markers.enabled} is false or when neither Dynmap nor
 * squaremap is installed. In either case the discoverer hands back the no-op publisher and no source is
 * read, so the integration holds no runtime state.
 *
 * <p>When a map plugin is present the wiring builds the {@link MapMarkerService} over read-side warp/spawn
 * sources, subscribes it to the in-process domain-event bus so a warp create, move or delete (and an opt-in
 * {@code /sethome}//{@code /delhome}) updates exactly that marker, and draws the whole layer off the tick.
 *
 * <p>The plugin enables at {@code load: STARTUP}, before any world exists, and a marker is drawn only into a
 * loaded world: a refresh during enable finds no world for any warp and draws nothing. So the first refresh is
 * handed to {@code whenWorldsUp}, which runs it once the worlds are up, and {@link Markers#redraw()} draws the
 * layer again on a reload. On disable it unsubscribes and clears the layer.
 */
@NullMarked
public final class MapMarkersWiring {

    private MapMarkersWiring() {}

    /**
     * Build and start the integration, returning its redraw and disable hooks, or inert hooks when nothing was
     * wired. {@code whenWorldsUp} runs the first refresh once the server has its worlds.
     */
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
        // Warps are read from the database itself: the warps module's cache is a different instance, and a cache
        // of our own would never hear of a warp created, moved or deleted after the first read.
        // Only warps and spawns have an enumerable source for the on-enable refresh. Homes have no
        // all-owners list (and are private), so they populate only via the opt-in HomeCreated/HomeDeleted
        // events the service handles directly: never bulk-rendered.
        return List.of(
                new WarpMarkerSource(WarpRepositories.uncached(persistence), settings),
                new SpawnMarkerSource(server, SpawnDirectories.jooq(persistence), settings, local));
    }

    /**
     * The integration's hooks.
     *
     * @param redraw draws every warp and spawn marker again, off the tick
     * @param stop unsubscribes from the bus and clears the rendered layer
     */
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
