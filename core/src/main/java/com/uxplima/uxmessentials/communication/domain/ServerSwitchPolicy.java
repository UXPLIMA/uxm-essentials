package com.uxplima.uxmessentials.communication.domain;

import java.time.Duration;
import java.util.Objects;

public record ServerSwitchPolicy(boolean hideSwitches, Duration window, boolean networkCount) {

    public static final ServerSwitchPolicy DEFAULT = new ServerSwitchPolicy(true, Duration.ofSeconds(3), false);

    public ServerSwitchPolicy {
        Objects.requireNonNull(window, "window");
        if (window.isNegative()) {
            throw new IllegalArgumentException("window must not be negative: " + window);
        }
    }
}
