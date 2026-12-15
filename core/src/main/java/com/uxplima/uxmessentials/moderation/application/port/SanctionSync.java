package com.uxplima.uxmessentials.moderation.application.port;

import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface SanctionSync {

    SanctionSync NONE = new SanctionSync() {
        @Override
        public void banChanged(PlayerRef target) {}

        @Override
        public void muteChanged(PlayerRef target) {}

        @Override
        public void ipBanChanged(String ip) {}
    };

    void banChanged(PlayerRef target);

    void muteChanged(PlayerRef target);

    void ipBanChanged(String ip);

    default void kickElsewhere(PlayerRef target, String server, Optional<String> reason) {}
}
