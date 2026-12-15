package com.uxplima.uxmessentials.teleport.domain;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public enum RequestDirection {
    TO_TARGET,

    TO_REQUESTER;

    public PlayerRef mover(PlayerRef requester, PlayerRef target) {
        return this == TO_TARGET ? requester : target;
    }

    public PlayerRef anchor(PlayerRef requester, PlayerRef target) {
        return this == TO_TARGET ? target : requester;
    }
}
