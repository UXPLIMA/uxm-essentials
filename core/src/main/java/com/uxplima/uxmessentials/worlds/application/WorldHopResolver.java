package com.uxplima.uxmessentials.worlds.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.hop.HopCharge;
import com.uxplima.uxmessentials.shared.application.hop.HopKind;
import com.uxplima.uxmessentials.shared.application.hop.HopNotice;
import com.uxplima.uxmessentials.shared.application.hop.HopNotices;
import com.uxplima.uxmessentials.shared.application.hop.HopResolution;
import com.uxplima.uxmessentials.shared.application.hop.HopResolver;
import com.uxplima.uxmessentials.shared.application.hop.HopSettlement;
import com.uxplima.uxmessentials.shared.application.hop.port.PendingHop;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmessentials.worlds.application.port.SpawnSafety;
import com.uxplima.uxmessentials.worlds.application.port.WorldEngine;
import com.uxplima.uxmessentials.worlds.application.port.WorldEntryFee;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import com.uxplima.uxmessentials.worlds.application.port.WorldTeleporter;
import com.uxplima.uxmessentials.worlds.domain.AccessDecision;
import com.uxplima.uxmessentials.worlds.domain.ManagedWorld;
import com.uxplima.uxmessentials.worlds.domain.WorldTeleportCause;
import com.uxplima.uxmessentials.worlds.domain.WorldsMessageKey;
import com.uxplima.uxmessentials.worlds.domain.event.WorldEntryDenied;

public final class WorldHopResolver implements HopResolver {

    public static final String BYPASS_SAFETY = DestinationPermissions.WORLD_BYPASS_SAFETY;

    private static final HopNotices NOTICES = new HopNotices(
            "world",
            Map.of(
                    HopNotice.SENDING, WorldsMessageKey.WORLD_CROSS_SERVER_SENDING,
                    HopNotice.ARRIVED, WorldsMessageKey.WORLD_CROSS_SERVER_ARRIVED,
                    HopNotice.TIMED_OUT, WorldsMessageKey.WORLD_CROSS_SERVER_TIMED_OUT,
                    HopNotice.MISROUTED, WorldsMessageKey.WORLD_CROSS_SERVER_MISROUTED,
                    HopNotice.FAILED, WorldsMessageKey.WORLD_CROSS_SERVER_FAILED,
                    HopNotice.UNAVAILABLE, WorldsMessageKey.WORLD_CROSS_SERVER_UNAVAILABLE,
                    HopNotice.BUSY, SharedMessageKey.COMMON_HOP_BUSY,
                    HopNotice.REFUNDED, WorldsMessageKey.WORLD_CROSS_SERVER_REFUNDED));

    private final WorldRepository repository;
    private final WorldEngine engine;
    private final WorldAccessPolicy policy;
    private final WorldTeleporter teleporter;
    private final WorldEntryFee entryFee;
    private final SpawnSafety safety;
    private final Permissions permissions;
    private final DomainEventPublisher events;
    private final Notifier notifier;
    private final Scheduler scheduler;

    public WorldHopResolver(
            WorldRepository repository,
            WorldEngine engine,
            WorldAccessPolicy policy,
            WorldTeleporter teleporter,
            WorldEntryFee entryFee,
            SpawnSafety safety,
            Permissions permissions,
            DomainEventPublisher events,
            Notifier notifier,
            Scheduler scheduler) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.teleporter = Objects.requireNonNull(teleporter, "teleporter");
        this.entryFee = Objects.requireNonNull(entryFee, "entryFee");
        this.safety = Objects.requireNonNull(safety, "safety");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.events = Objects.requireNonNull(events, "events");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public HopKind kind() {
        return HopKind.WORLD;
    }

    @Override
    public HopNotices notices() {
        return NOTICES;
    }

    @Override
    public String label(PendingHop hop) {
        return WorldHopTarget.decode(hop.target())
                .map(target -> target.world().value())
                .orElse(hop.target());
    }

    @Override
    public HopResolution resolve(PendingHop hop) {
        Optional<WorldHopTarget> target = WorldHopTarget.decode(hop.target());
        if (target.isEmpty()) {
            return HopResolution.unreachable(hop.target());
        }
        String label = target.get().world().value();
        Optional<ManagedWorld> found = repository.find(target.get().world());
        if (found.isEmpty()) {
            return HopResolution.unreachable(label);
        }
        ManagedWorld world = found.get();
        boolean staff = target.get().staff();
        return HopResolution.landsAt(label, (who, onLanded, onMissed) -> land(who, world, staff, onLanded, onMissed));
    }

    private void land(PlayerRef who, ManagedWorld world, boolean staff, Runnable onLanded, Runnable onMissed) {
        try {
            scheduler.onGlobal(() -> landFromGlobal(who, world, staff, onLanded, onMissed), onMissed);
        } catch (RuntimeException unscheduled) {
            onMissed.run();
        }
    }

    private void landFromGlobal(
            PlayerRef who, ManagedWorld world, boolean staff, Runnable onLanded, Runnable onMissed) {
        try {
            if (!engine.isLoaded(world.name()) && engine.load(world).isErr()) {
                onMissed.run();
                return;
            }
            Optional<Position> spawn = engine.spawnPoint(world.name());
            if (spawn.isEmpty()) {
                onMissed.run();
                return;
            }
            Position at = spawn.get();
            scheduler.onRegion(at, () -> judgeThenArrive(who, world, at, staff, onLanded, onMissed), onMissed);
        } catch (RuntimeException failed) {
            onMissed.run();
        }
    }

    private void judgeThenArrive(
            PlayerRef who, ManagedWorld world, Position spawn, boolean staff, Runnable onLanded, Runnable onMissed) {
        boolean safe = isSafe(spawn);
        try {
            scheduler.onEntity(
                    who, () -> arriveIfAllowed(who, world, spawn, staff, safe, onLanded, onMissed), onMissed);
        } catch (RuntimeException unscheduled) {
            onMissed.run();
        }
    }

    private void arriveIfAllowed(
            PlayerRef who,
            ManagedWorld world,
            Position spawn,
            boolean staff,
            boolean safe,
            Runnable onLanded,
            Runnable onMissed) {
        if (!staff) {
            AccessDecision decision = policy.decide(who, world);
            if (!decision.allowed()) {
                events.publish(new WorldEntryDenied(world.name(), who, decision));
                notifier.send(
                        who,
                        WorldTeleportService.denialKey(decision),
                        WorldTeleportService.denialPlaceholders(decision, world));
                onMissed.run();
                return;
            }
        }
        if (!safe && !permissions.has(who, BYPASS_SAFETY)) {
            notifier.send(
                    who,
                    WorldsMessageKey.WORLD_CROSS_SERVER_UNSAFE,
                    Map.of("world", world.name().value()));
            onMissed.run();
            return;
        }
        teleporter.arrive(who, spawn, staff ? WorldTeleportCause.ADMIN : WorldTeleportCause.SPAWN, onLanded, onMissed);
    }

    private boolean isSafe(Position spawn) {
        try {
            return safety.isSafe(spawn);
        } catch (RuntimeException unreadable) {
            return false;
        }
    }

    @Override
    public boolean refund(PlayerRef who, HopCharge charge) {
        return entryFee.refund(who, charge.amount(), charge.currencyId());
    }

    @Override
    public boolean settle(PlayerRef who, HopSettlement settlement, HopCharge charge) {
        return false;
    }
}
