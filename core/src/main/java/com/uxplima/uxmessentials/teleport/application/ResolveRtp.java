package com.uxplima.uxmessentials.teleport.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.WorldLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.application.port.SafeLocationQueue;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.RtpSafeLocation;
import com.uxplima.uxmessentials.teleport.domain.TeleportError;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;

public final class ResolveRtp {

    private final SafeLocationQueue queue;
    private final WorldLookup worlds;
    private final TeleportEngine engine;
    private final Notifier notifier;
    private final TeleportSettings settings;

    public ResolveRtp(
            SafeLocationQueue queue,
            WorldLookup worlds,
            TeleportEngine engine,
            Notifier notifier,
            TeleportSettings settings) {
        this.queue = Objects.requireNonNull(queue, "queue");
        this.worlds = Objects.requireNonNull(worlds, "worlds");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public Result<Unit, TeleportError> background(PlayerRef who, WorldRef requestedWorld) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(requestedWorld, "requestedWorld");
        Optional<WorldRef> resolved = resolveWorld(requestedWorld);
        if (resolved.isEmpty()) {
            notifier.send(who, TeleportMessageKey.RTP_DISALLOWED);
            return Result.err(TeleportError.RTP_WORLD_DISALLOWED);
        }
        Result<Unit, TeleportError> gate = engine.gateRandom(who);
        if (gate.isErr()) {
            return gate;
        }
        WorldRef world = resolved.get();
        Optional<RtpSafeLocation> location = queue.poll(world);
        queue.requestRefill(world);
        if (location.isEmpty()) {
            notifier.send(who, TeleportMessageKey.RTP_NO_LOCATION);
            return Result.err(TeleportError.RTP_NO_SAFE_LOCATION);
        }
        engine.launchRandom(who, Destination.at(location.get().position()));
        return Result.ok();
    }

    public Result<Unit, TeleportError> firstJoin(PlayerRef who, WorldRef requestedWorld) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(requestedWorld, "requestedWorld");
        Optional<WorldRef> resolved = resolveWorld(requestedWorld);
        if (resolved.isEmpty()) {
            return Result.err(TeleportError.RTP_WORLD_DISALLOWED);
        }
        WorldRef world = resolved.get();
        Optional<RtpSafeLocation> location = queue.poll(world);
        queue.requestRefill(world);
        if (location.isEmpty()) {
            return Result.err(TeleportError.RTP_NO_SAFE_LOCATION);
        }
        engine.arriveRandomImmediately(who, Destination.at(location.get().position()));
        return Result.ok();
    }

    private Optional<WorldRef> resolveWorld(WorldRef requested) {
        if (queue.hasQueue(requested)) {
            return Optional.of(requested);
        }
        return settings.rtpFallbackWorld(requested).flatMap(worlds::findByName).filter(queue::hasQueue);
    }
}
