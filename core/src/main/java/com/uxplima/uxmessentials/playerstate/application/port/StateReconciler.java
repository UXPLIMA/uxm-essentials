package com.uxplima.uxmessentials.playerstate.application.port;

import com.uxplima.uxmessentials.playerstate.domain.PlayerStateSnapshot;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface StateReconciler {

    void reconcile(PlayerRef who, PlayerStateSnapshot snapshot);
}
