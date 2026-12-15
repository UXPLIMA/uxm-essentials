package com.uxplima.uxmessentials.shared.adapter.outbound.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.display.AnimationSpec;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

@NullMarked
public record AnimationDef(AnimationSpec spec, Optional<Scroll> scroll, Optional<Gradient> gradient) {

    public AnimationDef {
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(scroll, "scroll");
        Objects.requireNonNull(gradient, "gradient");
    }

    public static AnimationDef frames(AnimationSpec spec) {
        return new AnimationDef(spec, Optional.empty(), Optional.empty());
    }

    public static AnimationDef scroll(AnimationSpec spec, Scroll params) {
        return new AnimationDef(spec, Optional.of(params), Optional.empty());
    }

    public static AnimationDef gradient(AnimationSpec spec, Gradient params) {
        return new AnimationDef(spec, Optional.empty(), Optional.of(params));
    }

    public static List<AnimationDef> parseAll(ConfigurationNode node, Logger log) {
        Objects.requireNonNull(node, "node");
        Objects.requireNonNull(log, "log");
        if (node.virtual() || !node.isMap()) {
            return List.of();
        }
        List<AnimationDef> defs = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                node.childrenMap().entrySet()) {
            String name = String.valueOf(entry.getKey());
            parseOne(name, entry.getValue(), log).ifPresent(defs::add);
        }
        return List.copyOf(defs);
    }

    private static Optional<AnimationDef> parseOne(String name, ConfigurationNode node, Logger log) {
        if (node.virtual() || !node.isMap()) {
            return Optional.empty();
        }
        AnimationSpec.AnimationType type = animationType(node.node("type"));
        if (type == null) {
            log.warn(
                    "event=animation_skipped name={} reason=unknown_type type={}",
                    name,
                    node.node("type").getString(""));
            return Optional.empty();
        }
        List<String> frames = strings(node.node("frames"));
        int interval = animationInterval(node.node("interval-ticks"));
        try {
            AnimationSpec spec = new AnimationSpec(name, type, frames, interval);
            return Optional.of(fromConfig(spec, node));
        } catch (IllegalArgumentException invalid) {
            log.warn("event=animation_skipped name={} reason={}", name, String.valueOf(invalid.getMessage()));
            return Optional.empty();
        }
    }

    private static AnimationDef fromConfig(AnimationSpec spec, ConfigurationNode node) {
        return switch (spec.type()) {
            case FRAMES -> frames(spec);
            case SCROLL ->
                scroll(
                        spec,
                        new Scroll(
                                node.node("window").getInt(16),
                                node.node("separator").getString(" ")));
            case GRADIENT ->
                gradient(
                        spec,
                        new Gradient(
                                strings(node.node("colors")), node.node("steps").getInt(20)));
        };
    }

    private static AnimationSpec.@Nullable AnimationType animationType(ConfigurationNode node) {
        String raw = node.getString("");
        if (raw.isBlank()) {
            return null;
        }
        try {
            return AnimationSpec.AnimationType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return null;
        }
    }

    private static int animationInterval(ConfigurationNode node) {
        int interval = node.getInt(1);
        return interval < 1 ? 1 : interval;
    }

    private static List<String> strings(ConfigurationNode node) {
        if (node.virtual() || !node.isList()) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (ConfigurationNode child : node.childrenList()) {
            String value = child.getString();
            if (value != null) {
                values.add(value);
            }
        }
        return List.copyOf(values);
    }

    public record Scroll(int window, String separator) {
        public Scroll {
            Objects.requireNonNull(separator, "separator");
            if (window < 1) {
                throw new IllegalArgumentException("scroll window must be >= 1: " + window);
            }
        }
    }

    public record Gradient(List<String> colors, int steps) {
        public Gradient {
            Objects.requireNonNull(colors, "colors");
            colors = List.copyOf(colors);
            if (colors.size() < 2) {
                throw new IllegalArgumentException("a gradient needs at least two colour stops");
            }
            if (steps < 1) {
                throw new IllegalArgumentException("gradient steps must be >= 1: " + steps);
            }
        }
    }
}
