package com.uxplima.uxmessentials.presence.application.port;

import java.util.Objects;

import com.uxplima.uxmessentials.presence.domain.NickState;

public sealed interface NickWrite {

    record Written(NickState state) implements NickWrite {

        public Written {
            Objects.requireNonNull(state, "state");
        }
    }

    record Taken() implements NickWrite {}

    record Stale() implements NickWrite {}
}
