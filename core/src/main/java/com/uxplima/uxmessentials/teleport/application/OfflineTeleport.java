package com.uxplima.uxmessentials.teleport.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.application.port.WorldLookup;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.application.port.JailGate;
import com.uxplima.uxmessentials.teleport.application.port.LogoutPositions;
import com.uxplima.uxmessentials.teleport.application.port.LogoutPositions.SavedSpot;
import com.uxplima.uxmessentials.teleport.application.port.PendingRelocations;
import com.uxplima.uxmessentials.teleport.application.port.RequestVisibility;
import com.uxplima.uxmessentials.teleport.application.port.TeleportExecutor;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.PendingRelocation;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;
import org.jspecify.annotations.Nullable;

public final class OfflineTeleport {

    public static final int MAX_MISSES = 3;

    private final LogoutPositions positions;
    private final PendingRelocations relocations;
    private final PlayerLookup players;
    private final NetworkPresence presence;
    private final WorldLookup worlds;
    private final RequestVisibility visibility;
    private final JailGate jail;
    private final TeleportExecutor executor;
    private final Scheduler scheduler;
    private final Notifier notifier;
    private final Clock clock;
    private final String server;
    private final Logger log;

    private final Set<UUID> waiting = ConcurrentHashMap.newKeySet();

    private volatile boolean indexLoaded;

    public OfflineTeleport(
            LogoutPositions positions,
            PendingRelocations relocations,
            PlayerLookup players,
            NetworkPresence presence,
            WorldLookup worlds,
            RequestVisibility visibility,
            JailGate jail,
            TeleportExecutor executor,
            Scheduler scheduler,
            Notifier notifier,
            Clock clock,
            String server,
            Logger log) {
        this.positions = Objects.requireNonNull(positions, "positions");
        this.relocations = Objects.requireNonNull(relocations, "relocations");
        this.players = Objects.requireNonNull(players, "players");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.worlds = Objects.requireNonNull(worlds, "worlds");
        this.visibility = Objects.requireNonNull(visibility, "visibility");
        this.jail = Objects.requireNonNull(jail, "jail");
        this.executor = Objects.requireNonNull(executor, "executor");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.server = Objects.requireNonNull(server, "server");
        this.log = Objects.requireNonNull(log, "log");
    }

    public void goTo(PlayerRef actor, String name) {
        Objects.requireNonNull(actor, "actor");
        offline(
                actor,
                name,
                target -> scheduler.async(() -> {
                    Optional<SavedSpot> saved;
                    try {
                        saved = positions.read(target.uuid());
                    } catch (RuntimeException unreadable) {
                        scheduler.onEntity(
                                actor, () -> tell(actor, TeleportMessageKey.TPOFFLINE_FAILED, target.name()));
                        return;
                    }
                    scheduler.onEntity(actor, () -> land(actor, target, saved));
                }));
    }

    public void bring(PlayerRef actor, String name, Position here) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(here, "here");
        offline(actor, name, target -> {
            PendingRelocation relocation = new PendingRelocation(
                    target.uuid(),
                    server,
                    here.world().uid(),
                    here.x(),
                    here.y(),
                    here.z(),
                    here.yaw(),
                    here.pitch(),
                    clock.instant(),
                    actor.uuid(),
                    0);
            scheduler.async(() -> {
                TeleportMessageKey reply = TeleportMessageKey.TPOFFLINE_MOVED;
                try {
                    relocations.save(relocation);
                    waiting.add(relocation.player());
                } catch (RuntimeException failed) {
                    log.error("the relocation of " + target.name() + " could not be stored", failed);
                    reply = TeleportMessageKey.TPOFFLINE_FAILED;
                }
                TeleportMessageKey answer = reply;
                scheduler.onEntity(actor, () -> tell(actor, answer, target.name()));
            });
        });
    }

    public void loadIndex() {
        scheduler.async(() -> {
            try {
                waiting.addAll(relocations.playersWaitingOn(server));
                indexLoaded = true;
            } catch (RuntimeException failed) {
                log.error("the players with a relocation waiting could not be loaded; every join will ask", failed);
            }
        });
    }

    public void arrive(PlayerRef who, @Nullable Runnable joinMove) {
        Objects.requireNonNull(who, "who");
        if (indexLoaded && !waiting.contains(who.uuid())) {
            if (joinMove != null && !jail.isJailed(who)) {
                joinMove.run();
            }
            return;
        }
        Runnable otherwise = joinMove == null ? OfflineTeleport::stay : joinMove;
        scheduler.async(() -> {
            if (jail.isJailed(who)) {
                log.info("event=join_move_held_jailed player={}", who.name());
                return;
            }
            Optional<PendingRelocation> found = waitingFor(who);
            if (found.isEmpty()) {
                scheduler.onEntity(who, otherwise);
                return;
            }
            PendingRelocation relocation = found.get();
            scheduler.onEntity(who, () -> placeIfLoaded(who, relocation, otherwise));
        });
    }

    private static void stay() {}

    private Optional<PendingRelocation> waitingFor(PlayerRef who) {
        try {
            Optional<PendingRelocation> found = relocations.find(who.uuid(), server);
            if (found.isEmpty()) {
                waiting.remove(who.uuid());
            }
            return found;
        } catch (RuntimeException failed) {
            log.error("the relocation of " + who.name() + " could not be read", failed);
            return Optional.empty();
        }
    }

    private void placeIfLoaded(PlayerRef who, PendingRelocation relocation, Runnable otherwise) {
        Optional<WorldRef> world = worlds.findByUid(relocation.world());
        if (world.isEmpty()) {
            log.info("event=relocation_world_missing player={} world={}", who.name(), relocation.world());
            otherwise.run();
            return;
        }
        Position at = new Position(
                world.get(), relocation.x(), relocation.y(), relocation.z(), relocation.yaw(), relocation.pitch());
        scheduler.async(() -> {
            if (!claimed(relocation)) {
                scheduler.onEntity(who, otherwise);
                return;
            }
            executor.teleport(
                    who, Destination.at(at), TeleportKind.ADMIN, OfflineTeleport::landed, () -> missed(relocation));
        });
    }

    private boolean claimed(PendingRelocation relocation) {
        try {
            boolean removed = relocations.claim(relocation);
            if (removed) {
                waiting.remove(relocation.player());
            }
            return removed;
        } catch (RuntimeException failed) {
            log.error("the relocation of " + relocation.player() + " could not be claimed", failed);
            return false;
        }
    }

    private void missed(PendingRelocation relocation) {
        PendingRelocation again = relocation.missedOnce();
        if (again.misses() >= MAX_MISSES) {
            log.warn(
                    "event=relocation_dropped player={} misses={} reason=the teleport kept missing",
                    relocation.player(),
                    again.misses());
            return;
        }
        log.warn("event=relocation_missed player={} misses={} of={}", relocation.player(), again.misses(), MAX_MISSES);
        scheduler.async(() -> {
            try {
                relocations.restore(again);
                waiting.add(relocation.player());
            } catch (RuntimeException failed) {
                log.error("the relocation of " + relocation.player() + " could not be put back", failed);
            }
        });
    }

    private static void landed() {}

    private void offline(PlayerRef actor, String name, Consumer<PlayerRef> then) {
        Objects.requireNonNull(name, "name");
        scheduler.async(() -> {
            NameMatch match = players.matchByName(name);
            scheduler.onEntity(
                    actor, () -> offline(actor, name, match).ifPresent(target -> notElsewhere(actor, target, then)));
        });
    }

    private void notElsewhere(PlayerRef actor, PlayerRef target, Consumer<PlayerRef> then) {
        Optional<OnlinePlayer> away =
                presence.find(target.uuid()).filter(online -> !online.server().equals(presence.localServer()));
        if (away.isEmpty()) {
            then.accept(target);
            return;
        }
        int seeLevel = visibility.seeLevel(actor);
        scheduler.async(() -> {
            boolean hidden = visibility.hiddenElsewhere(target, seeLevel);
            scheduler.onEntity(actor, () -> {
                if (hidden) {
                    then.accept(target);
                } else {
                    notifier.send(
                            actor,
                            TeleportMessageKey.TPOFFLINE_ELSEWHERE,
                            Map.of("player", target.name(), "server", away.get().server()));
                }
            });
        });
    }

    private Optional<PlayerRef> offline(PlayerRef actor, String name, NameMatch match) {
        Optional<PlayerRef> target = match.player();
        if (target.isEmpty()) {
            notifier.send(actor, match.miss(TeleportMessageKey.TPOFFLINE_UNKNOWN, Map.of("player", name)));
            return Optional.empty();
        }
        PlayerRef found = target.get();
        if (players.isOnline(found.uuid()) && !visibility.hides(found, actor, visibility.seeLevel(actor))) {
            tell(actor, TeleportMessageKey.TPOFFLINE_ONLINE, found.name());
            return Optional.empty();
        }
        return target;
    }

    private void land(PlayerRef actor, PlayerRef target, Optional<SavedSpot> saved) {
        if (saved.isEmpty()) {
            tell(actor, TeleportMessageKey.TPOFFLINE_UNKNOWN, target.name());
            return;
        }
        SavedSpot spot = saved.get();
        Optional<WorldRef> world = worldOf(spot);
        if (world.isEmpty()) {
            tell(actor, TeleportMessageKey.TPOFFLINE_WORLD_MISSING, target.name());
            return;
        }
        Position at = new Position(world.get(), spot.x(), spot.y(), spot.z(), spot.yaw(), spot.pitch());
        executor.teleport(actor, Destination.at(at), TeleportKind.ADMIN);
        notifier.send(actor, TeleportMessageKey.TP_DONE);
    }

    private Optional<WorldRef> worldOf(SavedSpot spot) {
        UUID uid = spot.worldUid();
        if (uid != null) {
            return worlds.findByUid(uid);
        }
        String dimension = spot.dimension();
        return dimension == null ? Optional.empty() : worlds.findByKey(dimension);
    }

    private void tell(PlayerRef actor, TeleportMessageKey key, String player) {
        notifier.send(actor, key, Map.of("player", player));
    }
}
