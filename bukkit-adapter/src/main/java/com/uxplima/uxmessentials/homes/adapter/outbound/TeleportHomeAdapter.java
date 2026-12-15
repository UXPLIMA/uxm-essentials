package com.uxplima.uxmessentials.homes.adapter.outbound;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import com.uxplima.uxmessentials.homes.application.port.HomeTeleporter;
import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.shared.adapter.outbound.PlayerThread;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.application.teleport.TeleportOutcome;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.application.TeleportEngine;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TeleportHomeAdapter implements HomeTeleporter {

    private final TeleportEngine engine;
    private final Scheduler scheduler;

    public TeleportHomeAdapter(TeleportEngine engine, Scheduler scheduler) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public CompletionStage<TeleportOutcome> teleportTo(PlayerRef who, Home home) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(home, "home");
        CompletableFuture<TeleportOutcome> outcome = new CompletableFuture<>();
        PlayerThread.run(
                scheduler,
                who,
                () -> engine.launch(who, Destination.at(home.location()), TeleportKind.HOME, outcome::complete),
                () -> outcome.complete(TeleportOutcome.RETIRED));
        return outcome;
    }

    @Override
    public void arrive(PlayerRef who, Home home, Runnable onLanded, Runnable onMissed) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(home, "home");
        Objects.requireNonNull(onLanded, "onLanded");
        Objects.requireNonNull(onMissed, "onMissed");
        if (engine.arriveImmediately(who, Destination.at(home.location()), TeleportKind.HOME, onLanded, onMissed)
                .isErr()) {
            onMissed.run();
        }
    }
}
