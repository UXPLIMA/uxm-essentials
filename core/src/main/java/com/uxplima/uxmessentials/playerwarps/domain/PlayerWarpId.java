package com.uxplima.uxmessentials.playerwarps.domain;

public record PlayerWarpId(long value) {

    public PlayerWarpId {
        if (value <= 0) {
            throw new IllegalArgumentException("player warp id must be positive: " + value);
        }
    }

    public static PlayerWarpId of(long value) {
        return new PlayerWarpId(value);
    }
}
