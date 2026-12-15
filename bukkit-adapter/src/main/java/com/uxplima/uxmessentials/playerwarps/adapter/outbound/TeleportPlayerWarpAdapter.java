package com.uxplima.uxmessentials.playerwarps.adapter.outbound;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpTeleporter;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.shared.adapter.outbound.PlayerThread;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.application.teleport.TeleportOutcome;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.application.TeleportEngine;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import com.uxplima.uxmessentials.warps.adapter.WarpTeleportRegistry;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TeleportPlayerWarpAdapter implements PlayerWarpTeleporter {

    private final TeleportEngine engine;
    private final WarpTeleportRegistry registry;
    private final Scheduler scheduler;

    public TeleportPlayerWarpAdapter(TeleportEngine engine, WarpTeleportRegistry registry, Scheduler scheduler) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.registry = Objects.requireNonNull(registry, "registry");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public boolean admits(PlayerRef who, PlayerWarp warp) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(warp, "warp");
        return engine.gateHop(who, destinationOf(warp), TeleportKind.WARP).isOk();
    }

    @Override
    public CompletionStage<TeleportOutcome> teleportTo(PlayerRef who, PlayerWarp warp) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(warp, "warp");
        registry.register(who.uuid(), warp);
        CompletableFuture<TeleportOutcome> outcome = new CompletableFuture<>();
        PlayerThread.run(
                scheduler,
                who,
                () -> engine.launch(who, destinationOf(warp), TeleportKind.WARP, outcome::complete),
                () -> {
                    registry.getAndRemove(who.uuid());
                    outcome.complete(TeleportOutcome.RETIRED);
                });
        return outcome;
    }

    @Override
    public void arrive(PlayerRef who, PlayerWarp warp, Runnable onLanded, Runnable onMissed) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(warp, "warp");
        Objects.requireNonNull(onLanded, "onLanded");
        Objects.requireNonNull(onMissed, "onMissed");
        registry.register(who.uuid(), warp);
        if (engine.arriveImmediately(who, destinationOf(warp), TeleportKind.WARP, onLanded, onMissed)
                .isErr()) {
            registry.getAndRemove(who.uuid());
            onMissed.run();
        }
    }

    private static Destination destinationOf(PlayerWarp warp) {
        return Destination.at(warp.location(), warp.timing().warmup(), warp.ownCooldown());
    }
}
