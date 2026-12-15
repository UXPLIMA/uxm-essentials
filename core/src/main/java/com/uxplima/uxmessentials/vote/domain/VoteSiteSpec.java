package com.uxplima.uxmessentials.vote.domain;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

public record VoteSiteSpec(String name, String service, Optional<String> url, Duration cooldown) {

    public VoteSiteSpec {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("site name must not be blank");
        }
        Objects.requireNonNull(service, "service");
        if (service.isBlank()) {
            throw new IllegalArgumentException("site service must not be blank");
        }
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(cooldown, "cooldown");
        if (cooldown.isNegative()) {
            throw new IllegalArgumentException("cooldown must not be negative: " + cooldown);
        }
    }

    public VoteSiteSpec(String name, Optional<String> url, Duration cooldown) {
        this(name, name, url, cooldown);
    }
}
