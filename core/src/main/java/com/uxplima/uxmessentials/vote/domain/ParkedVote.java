package com.uxplima.uxmessentials.vote.domain;

import java.time.Instant;
import java.util.Objects;

public record ParkedVote(String name, String serviceName, Instant at, boolean exactCase) {

    public ParkedVote {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(serviceName, "serviceName");
        Objects.requireNonNull(at, "at");
    }
}
