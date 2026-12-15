package com.uxplima.uxmessentials.warps.application.port;

import java.util.concurrent.CompletionStage;

import com.uxplima.uxmessentials.shared.application.teleport.TeleportOutcome;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.warps.domain.Warp;

public interface WarpTeleporter {

    boolean admits(PlayerRef who, Warp warp);

    CompletionStage<TeleportOutcome> teleportTo(PlayerRef who, Warp warp);

    void arrive(PlayerRef who, Warp warp, Runnable onLanded, Runnable onMissed);
}
