package com.uxplima.uxmessentials.holograms.domain;

public record Transform(
        float translationX, float translationY, float translationZ, float scaleX, float scaleY, float scaleZ) {

    private static final float UNIT_SCALE = 1.0f;
    private static final float MAX_TRANSLATION = 256.0f;

    public static final Transform DEFAULT = new Transform(0f, 0f, 0f, UNIT_SCALE, UNIT_SCALE, UNIT_SCALE);

    public Transform {
        requireFiniteScale(scaleX, "scaleX");
        requireFiniteScale(scaleY, "scaleY");
        requireFiniteScale(scaleZ, "scaleZ");
        requireFiniteTranslation(translationX, "translationX");
        requireFiniteTranslation(translationY, "translationY");
        requireFiniteTranslation(translationZ, "translationZ");
    }

    public static Transform ofUniformScale(float scale) {
        return new Transform(0f, 0f, 0f, scale, scale, scale);
    }

    public Transform withScale(float x, float y, float z) {
        return new Transform(translationX, translationY, translationZ, x, y, z);
    }

    public Transform withUniformScale(float scale) {
        return new Transform(translationX, translationY, translationZ, scale, scale, scale);
    }

    public Transform withTranslation(float x, float y, float z) {
        return new Transform(x, y, z, scaleX, scaleY, scaleZ);
    }

    public boolean isUniformScale() {
        return scaleX == scaleY && scaleY == scaleZ;
    }

    public boolean hasTranslation() {
        return translationX != 0f || translationY != 0f || translationZ != 0f;
    }

    private static void requireFiniteScale(float value, String name) {
        if (!Float.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite: " + value);
        }
        if (value < Appearance.MIN_SCALE || value > Appearance.MAX_SCALE) {
            throw new IllegalArgumentException(
                    name + " out of range [" + Appearance.MIN_SCALE + ", " + Appearance.MAX_SCALE + "]: " + value);
        }
    }

    private static void requireFiniteTranslation(float value, String name) {
        if (!Float.isFinite(value) || Math.abs(value) > MAX_TRANSLATION) {
            throw new IllegalArgumentException(
                    name + " out of range [-" + MAX_TRANSLATION + ", " + MAX_TRANSLATION + "]: " + value);
        }
    }
}
