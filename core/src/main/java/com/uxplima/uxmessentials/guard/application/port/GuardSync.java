package com.uxplima.uxmessentials.guard.application.port;

import com.uxplima.uxmessentials.guard.domain.RegionKey;
import com.uxplima.uxmessentials.shared.domain.ServerScope;

public interface GuardSync {

    void changed(ServerScope scope, RegionKey key);

    GuardSync NONE = (scope, key) -> {};
}
