package com.uxplima.uxmessentials.teleport.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;

public interface TeleportExecutor {

    void teleport(PlayerRef who, Destination destination, TeleportKind kind);

    default void teleport(PlayerRef who, Destination destination, TeleportKind kind, Runnable onLanded) {
        teleport(who, destination, kind);
        onLanded.run();
    }

    default void teleport(
            PlayerRef who, Destination destination, TeleportKind kind, Runnable onLanded, Runnable onFailed) {
        teleport(who, destination, kind, onLanded);
    }

    default void relocate(PlayerRef who, Destination destination, TeleportKind kind, Runnable onLanded) {
        teleport(who, destination, kind, onLanded);
    }
}
