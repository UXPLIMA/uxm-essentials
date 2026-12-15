package com.uxplima.uxmessentials.playerstate.domain;

public record SpeedValue(double scale) {

    public static final SpeedValue DEFAULT_WALK = new SpeedValue(2.0);

    public static final SpeedValue DEFAULT_FLY = new SpeedValue(1.0);

    public static final double MAX_SCALE = 10.0;

    private static final float MAX_MULTIPLIER = 0.99f;

    public SpeedValue {
        if (scale < 0.0) {
            scale = 0.0;
        } else if (scale > MAX_SCALE) {
            scale = MAX_SCALE;
        }
    }

    public static SpeedValue of(double raw) {
        return new SpeedValue(raw);
    }

    public float toWalkMultiplier() {
        return multiplier();
    }

    public float toFlyMultiplier() {
        return multiplier();
    }

    private float multiplier() {
        return Math.min((float) (scale / MAX_SCALE), MAX_MULTIPLIER);
    }
}
