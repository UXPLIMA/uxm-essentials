package com.uxplima.uxmessentials.holograms.domain;

import java.util.Objects;

public record Appearance(
        Billboard billboard,
        int backgroundArgb,
        boolean textShadow,
        int brightnessBlock,
        int brightnessSky,
        Transform transform,
        int lineWidth,
        float viewRange,
        boolean seeThrough,
        TextAlignment alignment,
        float shadowRadius,
        float shadowStrength,
        int glowArgb,
        int textOpacity) {

    public static final int DEFAULT_BACKGROUND = Integer.MIN_VALUE;

    public static final int DEFAULT_BRIGHTNESS = -1;

    public static final float DEFAULT_SHADOW = -1.0f;

    public static final int DEFAULT_GLOW = Integer.MIN_VALUE;

    public static final int DEFAULT_OPACITY = Integer.MIN_VALUE;

    private static final int MIN_OPACITY = 0;
    private static final int MAX_OPACITY = 255;

    private static final float DEFAULT_SCALE = 1.0f;
    private static final int DEFAULT_LINE_WIDTH = 200;
    private static final float DEFAULT_VIEW_RANGE = 1.0f;

    static final float MIN_SCALE = 0.05f;
    static final float MAX_SCALE = 64.0f;
    private static final int MIN_LINE_WIDTH = 1;
    private static final int MAX_LINE_WIDTH = 4000;
    private static final float MIN_VIEW_RANGE = 0.0f;
    private static final float MAX_VIEW_RANGE = 256.0f;
    private static final int MAX_LIGHT = 15;
    private static final float MIN_SHADOW = 0.0f;
    private static final float MAX_SHADOW = 100.0f;

    public Appearance {
        Objects.requireNonNull(billboard, "billboard");
        Objects.requireNonNull(transform, "transform");
        Objects.requireNonNull(alignment, "alignment");
        if (lineWidth < MIN_LINE_WIDTH || lineWidth > MAX_LINE_WIDTH) {
            throw new IllegalArgumentException(
                    "lineWidth out of range [" + MIN_LINE_WIDTH + ", " + MAX_LINE_WIDTH + "]: " + lineWidth);
        }
        if (viewRange < MIN_VIEW_RANGE || viewRange > MAX_VIEW_RANGE) {
            throw new IllegalArgumentException(
                    "viewRange out of range [" + MIN_VIEW_RANGE + ", " + MAX_VIEW_RANGE + "]: " + viewRange);
        }
        if (!isDefaultBrightness(brightnessBlock) && (brightnessBlock < 0 || brightnessBlock > MAX_LIGHT)) {
            throw new IllegalArgumentException("brightnessBlock out of range [0, 15]: " + brightnessBlock);
        }
        if (!isDefaultBrightness(brightnessSky) && (brightnessSky < 0 || brightnessSky > MAX_LIGHT)) {
            throw new IllegalArgumentException("brightnessSky out of range [0, 15]: " + brightnessSky);
        }
        if (!isDefaultShadow(shadowRadius) && (shadowRadius < MIN_SHADOW || shadowRadius > MAX_SHADOW)) {
            throw new IllegalArgumentException("shadowRadius out of range [0, 100]: " + shadowRadius);
        }
        if (!isDefaultShadow(shadowStrength) && (shadowStrength < MIN_SHADOW || shadowStrength > MAX_SHADOW)) {
            throw new IllegalArgumentException("shadowStrength out of range [0, 100]: " + shadowStrength);
        }
        if (textOpacity != DEFAULT_OPACITY && (textOpacity < MIN_OPACITY || textOpacity > MAX_OPACITY)) {
            throw new IllegalArgumentException("textOpacity out of range [0, 255]: " + textOpacity);
        }
    }

    public Appearance(
            Billboard billboard,
            int backgroundArgb,
            boolean textShadow,
            int brightnessBlock,
            int brightnessSky,
            float scale,
            int lineWidth,
            float viewRange) {
        this(
                billboard,
                backgroundArgb,
                textShadow,
                brightnessBlock,
                brightnessSky,
                Transform.ofUniformScale(scale),
                lineWidth,
                viewRange,
                false,
                TextAlignment.CENTER,
                DEFAULT_SHADOW,
                DEFAULT_SHADOW,
                DEFAULT_GLOW,
                DEFAULT_OPACITY);
    }

    public static Appearance defaults() {
        return new Appearance(
                Billboard.CENTER,
                DEFAULT_BACKGROUND,
                false,
                DEFAULT_BRIGHTNESS,
                DEFAULT_BRIGHTNESS,
                DEFAULT_SCALE,
                DEFAULT_LINE_WIDTH,
                DEFAULT_VIEW_RANGE);
    }

    public static float clampScale(float raw) {
        return Math.min(MAX_SCALE, Math.max(MIN_SCALE, raw));
    }

    public static int clampLineWidth(int raw) {
        return Math.min(MAX_LINE_WIDTH, Math.max(MIN_LINE_WIDTH, raw));
    }

    public static float clampViewRange(float raw) {
        return Math.min(MAX_VIEW_RANGE, Math.max(MIN_VIEW_RANGE, raw));
    }

    public static float clampShadow(float raw) {
        return Math.min(MAX_SHADOW, Math.max(MIN_SHADOW, raw));
    }

    public static float clampTranslation(float raw) {
        float limit = MAX_VIEW_RANGE;
        return Math.min(limit, Math.max(-limit, raw));
    }

    public static int clampOpacity(int raw) {
        return Math.min(MAX_OPACITY, Math.max(MIN_OPACITY, raw));
    }

    public static boolean isDefaultBrightness(int brightness) {
        return brightness == DEFAULT_BRIGHTNESS;
    }

    public static boolean isDefaultShadow(float shadow) {
        return shadow == DEFAULT_SHADOW;
    }

    public float scale() {
        return transform.scaleX();
    }

    public boolean hasBackground() {
        return backgroundArgb != DEFAULT_BACKGROUND;
    }

    public boolean hasBrightness() {
        return !isDefaultBrightness(brightnessBlock) || !isDefaultBrightness(brightnessSky);
    }

    public boolean hasShadowRadius() {
        return !isDefaultShadow(shadowRadius);
    }

    public boolean hasShadowStrength() {
        return !isDefaultShadow(shadowStrength);
    }

    public boolean hasGlow() {
        return glowArgb != DEFAULT_GLOW;
    }

    public boolean hasTextOpacity() {
        return textOpacity != DEFAULT_OPACITY;
    }

    AppearanceBuilder toBuilder() {
        return new AppearanceBuilder(this);
    }

    public Appearance withBillboard(Billboard value) {
        return toBuilder().billboard(Objects.requireNonNull(value, "value")).build();
    }

    public Appearance withBackgroundArgb(int value) {
        return toBuilder().backgroundArgb(value).build();
    }

    public Appearance withTextShadow(boolean value) {
        return toBuilder().textShadow(value).build();
    }

    public Appearance withBrightness(int block, int sky) {
        return toBuilder().brightness(block, sky).build();
    }

    public Appearance withScale(float value) {
        return withTransform(transform.withUniformScale(value));
    }

    public Appearance withScale(float x, float y, float z) {
        return withTransform(transform.withScale(x, y, z));
    }

    public Appearance withTranslation(float x, float y, float z) {
        return withTransform(transform.withTranslation(x, y, z));
    }

    public Appearance withTransform(Transform value) {
        return toBuilder().transform(Objects.requireNonNull(value, "value")).build();
    }

    public Appearance withLineWidth(int value) {
        return toBuilder().lineWidth(value).build();
    }

    public Appearance withViewRange(float value) {
        return toBuilder().viewRange(value).build();
    }

    public Appearance withSeeThrough(boolean value) {
        return toBuilder().seeThrough(value).build();
    }

    public Appearance withAlignment(TextAlignment value) {
        return toBuilder().alignment(Objects.requireNonNull(value, "value")).build();
    }

    public Appearance withShadowRadius(float value) {
        return toBuilder().shadowRadius(value).build();
    }

    public Appearance withShadowStrength(float value) {
        return toBuilder().shadowStrength(value).build();
    }

    public Appearance withGlowArgb(int value) {
        return toBuilder().glowArgb(value).build();
    }

    public Appearance withTextOpacity(int value) {
        return toBuilder().textOpacity(value).build();
    }
}
