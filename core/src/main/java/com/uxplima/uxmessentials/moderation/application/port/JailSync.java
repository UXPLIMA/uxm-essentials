package com.uxplima.uxmessentials.moderation.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface JailSync {

    JailSync NONE = new JailSync() {
        @Override
        public void jailChanged(PlayerRef target, boolean jailed) {}

        @Override
        public void hopFailed(PlayerRef target, String jail) {}
    };

    void jailChanged(PlayerRef target, boolean jailed);

    void hopFailed(PlayerRef target, String jail);
}
