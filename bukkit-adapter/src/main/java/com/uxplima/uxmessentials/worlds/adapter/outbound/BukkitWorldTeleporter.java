package com.uxplima.uxmessentials.worlds.adapter.outbound;

import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.teleport.TeleportOutcome;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.teleport.application.TeleportEngine;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import com.uxplima.uxmessentials.worlds.application.port.WorldTeleporter;
import com.uxplima.uxmessentials.worlds.domain.WorldTeleportCause;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitWorldTeleporter implements WorldTeleporter {

    private final TeleportEngine engine;
    private final ForcedWorldEntryMarker marker;

    public BukkitWorldTeleporter(TeleportEngine engine, ForcedWorldEntryMarker marker) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.marker = Objects.requireNonNull(marker, "marker");
    }

    @Override
    public boolean teleport(PlayerRef who, Position to, WorldTeleportCause cause, Consumer<TeleportOutcome> outcome) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(cause, "cause");
        Objects.requireNonNull(outcome, "outcome");
        if (cause == WorldTeleportCause.VOID_RESCUE) {
            marker.mark(who.uuid());
            engine.relocateImmediately(who, Destination.at(to));
            outcome.accept(TeleportOutcome.LANDED);
            return true;
        }
        TeleportKind kind = kindOf(cause);
        if (cause == WorldTeleportCause.ADMIN) {
            marker.mark(who.uuid());
        }
        return engine.launch(who, Destination.at(to), kind, outcome).isOk();
    }

    @Override
    public void arrive(PlayerRef who, Position to, WorldTeleportCause cause, Runnable onLanded, Runnable onMissed) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(cause, "cause");
        Objects.requireNonNull(onLanded, "onLanded");
        Objects.requireNonNull(onMissed, "onMissed");
        if (cause != WorldTeleportCause.SPAWN) {
            marker.mark(who.uuid());
        }
        if (engine.arriveImmediately(who, Destination.at(to), kindOf(cause), onLanded, onMissed)
                .isErr()) {
            marker.consume(who.uuid());
            onMissed.run();
        }
    }

    private static TeleportKind kindOf(WorldTeleportCause cause) {
        return switch (cause) {
            case SPAWN -> TeleportKind.SPAWN;
            case ADMIN, VOID_RESCUE -> TeleportKind.ADMIN;
        };
    }
}
