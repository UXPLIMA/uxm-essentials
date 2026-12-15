package com.uxplima.uxmessentials.presence.domain;

import java.util.Objects;
import java.util.Optional;

public record NickState(String nick, long version) {

    public static final NickState NONE = new NickState("", 0L);

    public NickState {
        Objects.requireNonNull(nick, "nick");
    }

    public Optional<String> value() {
        return nick.isEmpty() ? Optional.empty() : Optional.of(nick);
    }
}
