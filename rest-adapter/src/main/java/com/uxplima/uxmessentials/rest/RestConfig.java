package com.uxplima.uxmessentials.rest;

import java.util.Objects;

public record RestConfig(boolean enabled, String bind, int port, int requestsPerMinute, int maxSubscribers) {

    public static final RestConfig DORMANT = new RestConfig(false, "127.0.0.1", 8123, 120, 8);

    public RestConfig {
        Objects.requireNonNull(bind, "bind");
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("port must be between 1 and 65535: " + port);
        }
        if (requestsPerMinute < 1) {
            throw new IllegalArgumentException("requests-per-minute must be at least one: " + requestsPerMinute);
        }
        if (maxSubscribers < 1) {
            throw new IllegalArgumentException("max-subscribers must be at least one: " + maxSubscribers);
        }
    }

    public boolean isExposed() {
        return !"127.0.0.1".equals(bind) && !"localhost".equals(bind) && !"::1".equals(bind);
    }
}
