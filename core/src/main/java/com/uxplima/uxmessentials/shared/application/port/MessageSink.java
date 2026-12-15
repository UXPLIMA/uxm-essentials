package com.uxplima.uxmessentials.shared.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface MessageSink {

    void deliver(PlayerRef viewer, String renderedText);

    default void deliver(PlayerRef viewer, String renderedText, Runnable unreached) {
        deliver(viewer, renderedText);
    }
}
