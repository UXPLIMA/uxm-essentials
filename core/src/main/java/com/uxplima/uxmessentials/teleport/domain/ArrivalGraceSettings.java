package com.uxplima.uxmessentials.teleport.domain;

public record ArrivalGraceSettings(long seconds, boolean resistance, boolean slowFalling, boolean blockFallDamage) {

    public ArrivalGraceSettings {
        if (seconds < 0) {
            throw new IllegalArgumentException("seconds must be >= 0: " + seconds);
        }
    }

    public boolean enabled() {
        return seconds > 0 && (resistance || slowFalling || blockFallDamage);
    }

    public int durationTicks() {
        return Math.toIntExact(seconds * 20);
    }
}
