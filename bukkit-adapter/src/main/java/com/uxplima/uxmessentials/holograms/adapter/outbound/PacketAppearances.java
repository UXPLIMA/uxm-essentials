package com.uxplima.uxmessentials.holograms.adapter.outbound;

import java.util.Objects;

import org.bukkit.Color;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;

import com.uxplima.uxmessentials.holograms.domain.Appearance;
import com.uxplima.uxmessentials.holograms.domain.Billboard;
import com.uxplima.uxmessentials.holograms.domain.TextAlignment;
import com.uxplima.uxmessentials.holograms.domain.Transform;
import com.uxplima.uxmessentials.holograms.domain.Visibility;
import com.uxplima.uxmlib.packet.display.HologramAppearance;
import org.joml.Vector3f;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class PacketAppearances {

    static final int VANILLA_BACKGROUND = 0x40000000;

    static final double VANILLA_VIEW_BLOCKS = 64.0;

    private PacketAppearances() {}

    static HologramAppearance of(Appearance appearance) {
        Objects.requireNonNull(appearance, "appearance");
        Transform transform = appearance.transform();
        return new HologramAppearance(
                billboard(appearance.billboard()),
                Color.fromARGB(appearance.hasBackground() ? appearance.backgroundArgb() : VANILLA_BACKGROUND),
                appearance.textShadow(),
                appearance.seeThrough(),
                alignment(appearance.alignment()),
                appearance.lineWidth(),
                appearance.viewRange(),
                new Vector3f(transform.translationX(), transform.translationY(), transform.translationZ()),
                new Vector3f(transform.scaleX(), transform.scaleY(), transform.scaleZ()),
                appearance.hasTextOpacity() ? appearance.textOpacity() : HologramAppearance.FULL_OPACITY,
                appearance.hasGlow() ? appearance.glowArgb() : HologramAppearance.NO_GLOW,
                brightness(appearance, appearance.brightnessBlock()),
                brightness(appearance, appearance.brightnessSky()),
                appearance.hasShadowRadius() ? appearance.shadowRadius() : HologramAppearance.VANILLA_SHADOW,
                appearance.hasShadowStrength() ? appearance.shadowStrength() : HologramAppearance.VANILLA_SHADOW,
                HologramAppearance.DEFAULT_LINE_GAP);
    }

    static double viewDistance(Visibility visibility, Appearance appearance) {
        Objects.requireNonNull(visibility, "visibility");
        Objects.requireNonNull(appearance, "appearance");
        if (visibility.hasDistanceLimit()) {
            return visibility.distance();
        }
        return Math.max(1.0, appearance.viewRange() * VANILLA_VIEW_BLOCKS);
    }

    private static Display.Billboard billboard(Billboard billboard) {
        return switch (billboard) {
            case CENTER -> Display.Billboard.CENTER;
            case FIXED -> Display.Billboard.FIXED;
            case VERTICAL -> Display.Billboard.VERTICAL;
            case HORIZONTAL -> Display.Billboard.HORIZONTAL;
        };
    }

    private static TextDisplay.TextAlignment alignment(TextAlignment alignment) {
        return switch (alignment) {
            case CENTER -> TextDisplay.TextAlignment.CENTER;
            case LEFT -> TextDisplay.TextAlignment.LEFT;
            case RIGHT -> TextDisplay.TextAlignment.RIGHT;
        };
    }

    private static int brightness(Appearance appearance, int level) {
        if (!appearance.hasBrightness()) {
            return HologramAppearance.WORLD_BRIGHTNESS;
        }
        return Appearance.isDefaultBrightness(level) ? 0 : level;
    }
}
