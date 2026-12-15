package com.uxplima.uxmessentials.holograms.application.port;

import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record LeaderboardEntry(String name, String score) {

    public LeaderboardEntry {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(score, "score");
    }
}
