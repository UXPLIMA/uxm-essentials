package com.uxplima.uxmessentials.itemworld.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;

import com.uxplima.uxmessentials.itemworld.domain.PurgeSelection;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitEntityPurger {

    private BukkitEntityPurger() {}

    public static int purge(Player actor, PurgeSelection selection) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(selection, "selection");
        if (selection.scope() != PurgeSelection.Scope.RADIUS) {
            throw new IllegalArgumentException("purge handles only RADIUS sweeps; use purgeWorld for WORLD scope");
        }
        int removed = 0;
        for (Entity entity : nearby(actor, selection.radius())) {
            if (matches(entity, selection)) {
                entity.remove();
                removed++;
            }
        }
        return removed;
    }

    public static void purgeWorld(Scheduler scheduler, Player actor, PurgeSelection selection, IntConsumer onComplete) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(selection, "selection");
        Objects.requireNonNull(onComplete, "onComplete");
        if (selection.scope() != PurgeSelection.Scope.WORLD) {
            throw new IllegalArgumentException("purgeWorld handles only WORLD sweeps; use purge for RADIUS scope");
        }
        World world = actor.getWorld();
        scheduler.onGlobal(() -> fanOutRemovals(scheduler, world, selection, onComplete));
    }

    private static void fanOutRemovals(
            Scheduler scheduler, World world, PurgeSelection selection, IntConsumer onComplete) {
        List<Candidate> candidates = snapshot(world, selection);
        AtomicInteger removed = new AtomicInteger();
        AtomicInteger pending = new AtomicInteger(candidates.size() + 1);
        for (Candidate candidate : candidates) {
            scheduler.onRegion(candidate.position(), () -> {
                Entity live = candidate.entity();
                if (live.isValid() && matches(live, selection)) {
                    live.remove();
                    removed.incrementAndGet();
                }
                drain(pending, removed, onComplete);
            });
        }
        drain(pending, removed, onComplete);
    }

    private static void drain(AtomicInteger pending, AtomicInteger removed, IntConsumer onComplete) {
        if (pending.decrementAndGet() == 0) {
            onComplete.accept(removed.get());
        }
    }

    private static List<Candidate> snapshot(World world, PurgeSelection selection) {
        List<Candidate> candidates = new ArrayList<>();
        for (Entity entity : world.getEntities()) {
            if (matches(entity, selection)) {
                Location location = entity.getLocation();
                candidates.add(new Candidate(entity, BukkitRefs.toPosition(location)));
            }
        }
        return candidates;
    }

    private static Iterable<Entity> nearby(Player actor, int radius) {
        return actor.getNearbyEntities(radius, radius, radius);
    }

    private static boolean matches(Entity entity, PurgeSelection selection) {
        if (entity instanceof Player) {
            return false;
        }
        if (entity instanceof Tameable tameable && tameable.isTamed()) {
            return false;
        }
        return switch (selection.category()) {
            case MONSTERS -> entity instanceof Monster;
            case NAMED_TYPE ->
                selection.typeId().map(id -> typeMatches(entity.getType(), id)).orElse(false);
            case ALL_ENTITIES -> true;
        };
    }

    private static boolean typeMatches(EntityType type, String id) {
        Optional<EntityType> resolved = BukkitEntityResolver.spawnable("minecraft:" + id);
        if (resolved.isPresent()) {
            return type == resolved.get();
        }
        return type.name().toLowerCase(Locale.ROOT).equals(id);
    }

    private record Candidate(Entity entity, Position position) {}
}
