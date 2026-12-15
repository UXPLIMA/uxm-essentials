package com.uxplima.uxmessentials.messaging.application.port;

import com.uxplima.uxmessentials.messaging.domain.IgnoreList;
import com.uxplima.uxmessentials.messaging.domain.IgnoreScope;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface IgnoreStore {

    IgnoreList load(PlayerRef owner);

    void ignore(PlayerRef owner, PlayerRef ignored, IgnoreScope scope);

    void unignore(PlayerRef owner, PlayerRef ignored);
}
