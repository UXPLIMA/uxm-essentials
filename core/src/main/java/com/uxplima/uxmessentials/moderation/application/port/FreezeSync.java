package com.uxplima.uxmessentials.moderation.application.port;

import java.time.Instant;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface FreezeSync {

    FreezeSync NONE = new FreezeSync() {
        @Override
        public void freezeChanged(PlayerRef target, boolean frozen, Instant at, String heldOn) {}

        @Override
        public void cleared(Instant at) {}
    };

    void freezeChanged(PlayerRef target, boolean frozen, Instant at, String heldOn);

    void cleared(Instant at);
}
