package com.uxplima.uxmessentials.playerwarps.application.port;

import java.util.concurrent.CompletionStage;

import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.shared.application.teleport.TeleportOutcome;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PlayerWarpTeleporter {

    boolean admits(PlayerRef who, PlayerWarp warp);

    CompletionStage<TeleportOutcome> teleportTo(PlayerRef who, PlayerWarp warp);

    void arrive(PlayerRef who, PlayerWarp warp, Runnable onLanded, Runnable onMissed);
}
