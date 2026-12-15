package com.uxplima.uxmessentials.nametags.adapter.outbound;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.nametags.domain.NametagAppearance;
import com.uxplima.uxmlib.nametag.Alignment;
import com.uxplima.uxmlib.nametag.Appearance;
import com.uxplima.uxmlib.nametag.Billboard;
import org.joml.Vector3f;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class NametagAppearanceMapper {

    private static final int DEFAULT_OBSCURED_OPACITY = 64;

    private NametagAppearanceMapper() {}

    public static Appearance toAppearance(NametagAppearance appearance) {
        Objects.requireNonNull(appearance, "appearance");
        Appearance defaults = Appearance.defaults();
        int lineWidth = Math.max(0, appearance.lineWidth().orElse(defaults.lineWidth()));
        float viewRange = appearance.viewRange().isPresent()
                ? (float) appearance.viewRange().getAsDouble()
                : defaults.viewRange();
        int obscured = appearance.obscuredOpacity().orElse(DEFAULT_OBSCURED_OPACITY);
        return new Appearance(
                billboard(appearance.billboard()),
                backgroundArgb(appearance.backgroundColor(), appearance),
                appearance.textShadow(),
                appearance.seeThrough(),
                Alignment.CENTER,
                lineWidth,
                viewRange,
                new Vector3f(0f, (float) appearance.yOffset(), 0f),
                new Vector3f((float) appearance.scale()),
                defaults.interpolationDurationTicks(),
                appearance.hideThroughBlocks(),
                obscured);
    }

    static Billboard billboard(String raw) {
        try {
            return Billboard.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return Billboard.CENTER;
        }
    }

    static int backgroundArgb(Optional<String> rawColor, NametagAppearance appearance) {
        Argb base = parseArgb(rawColor);
        if (base == null) {
            return Appearance.defaults().backgroundArgb();
        }
        int alpha = appearance.backgroundOpacity().orElse(base.alpha());
        return (clampByte(alpha) << 24) | (base.red() << 16) | (base.green() << 8) | base.blue();
    }

    private static @Nullable Argb parseArgb(Optional<String> raw) {
        if (raw.isEmpty()) {
            return null;
        }
        String hex = raw.get().trim();
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        }
        if (hex.length() != 6 && hex.length() != 8) {
            return null;
        }
        try {
            long argb = Long.parseLong(hex, 16);
            int alpha = hex.length() == 6 ? 255 : (int) (argb >> 24) & 0xFF;
            return new Argb(alpha, (int) (argb >> 16) & 0xFF, (int) (argb >> 8) & 0xFF, (int) argb & 0xFF);
        } catch (NumberFormatException notHex) {
            return null;
        }
    }

    private static int clampByte(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private record Argb(int alpha, int red, int green, int blue) {}
}
