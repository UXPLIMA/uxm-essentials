package com.uxplima.uxmessentials.worlds.application.port;

import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.teleport.TeleportOutcome;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.worlds.domain.WorldTeleportCause;

public interface WorldTeleporter {

    default boolean teleport(PlayerRef who, Position to, WorldTeleportCause cause) {
        return teleport(who, to, cause, ended -> {});
    }

    boolean teleport(PlayerRef who, Position to, WorldTeleportCause cause, Consumer<TeleportOutcome> outcome);

    void arrive(PlayerRef who, Position to, WorldTeleportCause cause, Runnable onLanded, Runnable onMissed);
}
