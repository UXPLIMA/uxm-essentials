package com.uxplima.uxmessentials.worlds.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.worlds.domain.WorldError;
import com.uxplima.uxmessentials.worlds.domain.WorldName;

public interface WorldPregen {

    Result<Unit, WorldError> start(PlayerRef initiator, WorldName world, int radius);

    boolean cancel(WorldName world);

    boolean isRunning(WorldName world);

    void stopAll();
}
