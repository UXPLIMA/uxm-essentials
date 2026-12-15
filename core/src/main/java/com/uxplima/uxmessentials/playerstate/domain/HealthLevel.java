package com.uxplima.uxmessentials.playerstate.domain;

public record HealthLevel(double value) {

    public static HealthLevel of(double requested) {
        return new HealthLevel(Math.max(0.0, requested));
    }
}
