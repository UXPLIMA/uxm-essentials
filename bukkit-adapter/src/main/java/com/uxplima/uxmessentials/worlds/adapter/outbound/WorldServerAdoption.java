package com.uxplima.uxmessentials.worlds.adapter.outbound;

import java.io.UncheckedIOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.persistence.runtime.PersistenceException;
import com.uxplima.uxmessentials.persistence.worlds.CachedWorldRepository;
import com.uxplima.uxmessentials.persistence.worlds.WorldServerClaimer;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.BusPublisher;
import com.uxplima.uxmessentials.shared.adapter.outbound.bus.WorldSync;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.network.WorldChanged;
import com.uxplima.uxmessentials.worlds.application.port.WorldClaims;
import com.uxplima.uxmessentials.worlds.application.port.WorldServers;
import com.uxplima.uxmessentials.worlds.domain.NetworkWorld;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorldServerAdoption implements WorldClaims, WorldServers {

    interface Store {

        WorldServerClaimer.Claims claimPresent(String server, Collection<String> present, Map<String, String> uids);

        WorldServerClaimer.Claims adoptLoaded(String server, Map<String, String> loadedUids);

        boolean claimNamed(String server, String name);

        boolean keeps(String server, String name);

        int rename(String from, String to);
    }

    interface Worlds {

        Map<String, String> loadedUids();

        Map<String, Optional<String>> onDisk();
    }

    private final Scheduler scheduler;
    private final Logger log;
    private final String scope;
    private final boolean networkEnabled;
    private final String configuredName;
    private final Store store;
    private final Worlds worlds;
    private final Consumer<String> changed;
    private final BooleanSupplier adoptLoaded;

    public WorldServerAdoption(
            Persistence persistence,
            Scheduler scheduler,
            Logger log,
            String scope,
            boolean networkEnabled,
            String configuredName,
            BukkitWorldEngine engine,
            CachedWorldRepository cache,
            BusPublisher bus,
            BooleanSupplier adoptLoaded) {
        this(
                scheduler,
                log,
                scope,
                networkEnabled,
                configuredName,
                persistedStore(Objects.requireNonNull(persistence, "persistence")),
                engineWorlds(Objects.requireNonNull(engine, "engine")),
                world -> {
                    cache.reloadAll();
                    WorldSync.announce(bus, world);
                },
                adoptLoaded);
        Objects.requireNonNull(cache, "cache");
        Objects.requireNonNull(bus, "bus");
    }

    WorldServerAdoption(
            Scheduler scheduler,
            Logger log,
            String scope,
            boolean networkEnabled,
            String configuredName,
            Store store,
            Worlds worlds,
            Consumer<String> changed,
            BooleanSupplier adoptLoaded) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.scope = Objects.requireNonNull(scope, "scope");
        this.networkEnabled = networkEnabled;
        this.configuredName = Objects.requireNonNull(configuredName, "configuredName");
        this.store = Objects.requireNonNull(store, "store");
        this.worlds = Objects.requireNonNull(worlds, "worlds");
        this.changed = Objects.requireNonNull(changed, "changed");
        this.adoptLoaded = Objects.requireNonNull(adoptLoaded, "adoptLoaded");
    }

    private static Store persistedStore(Persistence persistence) {
        return new Store() {
            @Override
            public WorldServerClaimer.Claims claimPresent(
                    String server, Collection<String> present, Map<String, String> uids) {
                return WorldServerClaimer.claimPresent(persistence, server, present, uids);
            }

            @Override
            public WorldServerClaimer.Claims adoptLoaded(String server, Map<String, String> loadedUids) {
                return WorldServerClaimer.adoptLoaded(persistence, server, loadedUids);
            }

            @Override
            public boolean claimNamed(String server, String name) {
                return WorldServerClaimer.claimNamed(persistence, server, name);
            }

            @Override
            public boolean keeps(String server, String name) {
                return WorldServerClaimer.keeps(persistence, server, name);
            }

            @Override
            public int rename(String from, String to) {
                return WorldServerClaimer.rename(persistence, from, to);
            }
        };
    }

    private static Worlds engineWorlds(BukkitWorldEngine engine) {
        return new Worlds() {
            @Override
            public Map<String, String> loadedUids() {
                Map<String, String> loaded = new HashMap<>();
                for (WorldName name : engine.loadedWorldNames()) {
                    engine.uidOf(name).ifPresent(uid -> loaded.put(name.value(), uid.toString()));
                }
                return loaded;
            }

            @Override
            public Map<String, Optional<String>> onDisk() {
                Map<String, Optional<String>> disk = new HashMap<>();
                engine.scanWorldFolders().forEach((name, uid) -> disk.put(name.value(), uid.map(Object::toString)));
                return disk;
            }
        };
    }

    public void claimThen(Consumer<Boolean> reconcile) {
        Objects.requireNonNull(reconcile, "reconcile");
        scheduler.onGlobal(() -> {
            Map<String, String> loaded = worlds.loadedUids();
            scheduler.async(() -> {
                boolean claimed = claimPresent(loaded);
                scheduler.onGlobal(() -> reconcile.accept(claimed));
            });
        });
    }

    private boolean claimPresent(Map<String, String> loaded) {
        if (scope.equals(NetworkWorld.UNSCOPED)) {
            skipped();
            return true;
        }
        WorldServerClaimer.Claims claims;
        try {
            Map<String, Optional<String>> disk;
            try {
                disk = worlds.onDisk();
            } catch (UncheckedIOException unreadable) {
                log.warn(
                        "event=world_server_claim_failed server={} reason=folder_scan cause={} fix=check that the world"
                                + " folders are readable; the claim runs again at the next start",
                        scope,
                        String.valueOf(unreadable.getMessage()));
                return false;
            }
            Set<String> present = new HashSet<>(loaded.keySet());
            present.addAll(disk.keySet());
            Map<String, String> uids = new HashMap<>();
            disk.forEach((name, uid) -> uid.ifPresent(value -> uids.put(name, value)));
            uids.putAll(loaded);
            claims = store.claimPresent(scope, present, uids);
        } catch (RuntimeException unclaimed) {
            log.error("event=world_server_claim_failed server=" + scope + " reason=claim", unclaimed);
            return false;
        }
        try {
            if (report(claims)) {
                changed.accept(WorldChanged.SEVERAL);
            }
            if (adoptLoaded.getAsBoolean() && adoptFromTemplates(loaded)) {
                changed.accept(WorldChanged.SEVERAL);
            }
            return true;
        } catch (RuntimeException unadopted) {
            log.error("event=world_server_claim_failed server=" + scope + " reason=adopt", unadopted);
            return false;
        }
    }

    private boolean report(WorldServerClaimer.Claims claims) {
        if (!claims.ran()) {
            log.info(
                    "event=world_server_claim_skipped reason=already_claimed server={} fix=/worlds claim <world> for"
                            + " a world that arrived after this server's first start",
                    scope);
            return false;
        }
        if (claims.isEmpty()) {
            return false;
        }
        log.info(
                "event=world_server_claim server={} claimed={} worlds={} fix=/worlds setserver <from> <to> when"
                        + " a world belongs to another server",
                scope,
                claims.claimed().size(),
                String.join(",", claims.claimed()));
        conflicts(claims);
        return true;
    }

    private void conflicts(WorldServerClaimer.Claims claims) {
        if (claims.conflicting().isEmpty()) {
            return;
        }
        log.warn(
                "event=world_server_claim_conflict server={} worlds={} reason=the shared row recorded another"
                        + " uid than the world of that name here, so two different worlds shared one row and its"
                        + " settings before servers were recorded; this server keeps its own copy, check its"
                        + " settings",
                scope,
                String.join(",", claims.conflicting()));
    }

    private boolean adoptFromTemplates(Map<String, String> loaded) {
        WorldServerClaimer.Claims adopted = store.adoptLoaded(scope, loaded);
        if (adopted.isEmpty()) {
            return false;
        }
        log.info(
                "event=world_server_claim server={} claimed={} worlds={} by=adopt",
                scope,
                adopted.claimed().size(),
                String.join(",", adopted.claimed()));
        conflicts(adopted);
        return true;
    }

    private void skipped() {
        if (networkEnabled) {
            log.warn(
                    "event=world_server_claim_skipped reason=no_recorded_server server={} fix=set a unique"
                            + " network.server-name in config.conf; until then this server shares the unclaimed worlds"
                            + " with every server in the same state, and creates none of them that has no folder here",
                    configuredName);
            return;
        }
        log.info(
                "event=world_server_claim_skipped reason=standalone server={} fix=enable the network and set a unique"
                        + " network.server-name in config.conf to record this server on its worlds",
                configuredName);
    }

    @Override
    public boolean claim(WorldName name) {
        Objects.requireNonNull(name, "name");
        if (scope.equals(NetworkWorld.UNSCOPED)) {
            return false;
        }
        boolean claimed;
        try {
            claimed = store.claimNamed(scope, name.value());
        } catch (PersistenceException failed) {
            if (!keepsAfter(failed, name)) {
                throw failed;
            }
            log.error(
                    "event=world_server_claim_uncertain server=" + scope + " world=" + name.value()
                            + " reason=the write failed but this server keeps the world, so another claim of it ran at"
                            + " the same time or the commit went through; it is in /worlds list now",
                    failed);
            try {
                changed.accept(name.value());
            } catch (RuntimeException unreloaded) {
                unreloaded.addSuppressed(failed);
                throw unreloaded;
            }
            return false;
        }
        if (claimed) {
            log.info("event=world_server_claim server={} claimed=1 worlds={} by=command", scope, name.value());
            changed.accept(name.value());
        }
        return claimed;
    }

    private boolean keepsAfter(PersistenceException failed, WorldName name) {
        try {
            return store.keeps(scope, name.value());
        } catch (PersistenceException unreadable) {
            failed.addSuppressed(unreadable);
            return false;
        }
    }

    @Override
    public int rename(String from, String to) {
        int moved = store.rename(from, to);
        if (moved > 0) {
            changed.accept(WorldChanged.SEVERAL);
        }
        return moved;
    }
}
