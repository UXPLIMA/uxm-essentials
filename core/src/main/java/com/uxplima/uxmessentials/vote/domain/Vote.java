package com.uxplima.uxmessentials.vote.domain;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record Vote(PlayerRef voter, String serviceName, Instant at) {

    public Vote {
        Objects.requireNonNull(voter, "voter");
        Objects.requireNonNull(serviceName, "serviceName");
        Objects.requireNonNull(at, "at");
    }
}
