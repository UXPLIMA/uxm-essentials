package com.uxplima.uxmessentials.teleport.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface TeleportFlags {

    boolean acceptsRequests(PlayerRef who);

    boolean toggleRequests(PlayerRef who);

    void setAcceptsRequests(PlayerRef who, boolean accepting);

    boolean autoAccepts(PlayerRef who);

    boolean toggleAutoAccepts(PlayerRef who);

    boolean hasBlocked(PlayerRef target, PlayerRef requester);

    void block(PlayerRef blocker, PlayerRef requester);

    void unblock(PlayerRef blocker, PlayerRef requester);
}
