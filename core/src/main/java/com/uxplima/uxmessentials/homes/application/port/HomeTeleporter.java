package com.uxplima.uxmessentials.homes.application.port;

import java.util.concurrent.CompletionStage;

import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.shared.application.teleport.TeleportOutcome;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface HomeTeleporter {

    CompletionStage<TeleportOutcome> teleportTo(PlayerRef who, Home home);

    void arrive(PlayerRef who, Home home, Runnable onLanded, Runnable onMissed);
}
