package com.uxplima.uxmessentials.survival.domain;

public record DropChance(double percent) {

    public static final int RESOLUTION = 10_000;

    public DropChance {
        if (!Double.isFinite(percent)) {
            throw new IllegalArgumentException("percent must be finite: " + percent);
        }
        percent = Math.max(0.0, Math.min(100.0, percent));
    }

    public boolean isNever() {
        return percent <= 0.0;
    }

    public boolean isAlways() {
        return percent >= 100.0;
    }

    public boolean drops(int draw) {
        if (draw < 0 || draw >= RESOLUTION) {
            throw new IllegalArgumentException("draw must be in [0, " + RESOLUTION + "): " + draw);
        }
        if (isNever()) {
            return false;
        }
        if (isAlways()) {
            return true;
        }
        int threshold = (int) Math.round(percent * (RESOLUTION / 100.0));
        return draw < threshold;
    }
}
