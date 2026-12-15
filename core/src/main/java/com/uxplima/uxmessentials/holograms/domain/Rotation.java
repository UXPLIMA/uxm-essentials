package com.uxplima.uxmessentials.holograms.domain;

public record Rotation(float yaw, float pitch) {

    public static final Rotation NONE = new Rotation(0f, 0f);

    private static final float FULL_TURN = 360f;

    public Rotation {
        yaw = normalise(yaw);
        pitch = normalise(pitch);
    }

    public static Rotation of(float yaw, float pitch) {
        return new Rotation(yaw, pitch);
    }

    public boolean isRotated() {
        return yaw != 0f || pitch != 0f;
    }

    private static float normalise(float degrees) {
        if (!Float.isFinite(degrees)) {
            throw new IllegalArgumentException("rotation angle must be finite: " + degrees);
        }
        float wrapped = degrees % FULL_TURN;
        return wrapped < 0f ? wrapped + FULL_TURN : wrapped;
    }
}
