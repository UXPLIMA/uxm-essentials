package com.uxplima.uxmessentials.moderation.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;

public interface JailCells {

    void move(PlayerRef target, Position cell, Runnable onLanded, Runnable onMissed);

    boolean hasWorld(WorldRef world);
}
