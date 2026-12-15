package com.uxplima.uxmessentials.shared.adapter.outbound.hud;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.uxmessentials.shared.display.AnimationSpec;
import com.uxplima.uxmlib.hud.anim.GradientText;
import com.uxplima.uxmlib.hud.anim.ScrollingText;
import com.uxplima.uxmlib.hud.anim.TextAnimator;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class AnimationRegistry {

    private static final String PREFIX = "%anim_";

    private static final char SUFFIX = '%';

    private final MiniMessage miniMessage;
    private final AtomicReference<Map<String, Bound>> animations;
    private final AtomicLong tick = new AtomicLong(0L);

    public AnimationRegistry(List<AnimationDef> defs) {
        this(defs, MiniMessage.miniMessage());
    }

    AnimationRegistry(List<AnimationDef> defs, MiniMessage miniMessage) {
        Objects.requireNonNull(defs, "defs");
        this.miniMessage = Objects.requireNonNull(miniMessage, "miniMessage");
        this.animations = new AtomicReference<>(bindAll(defs));
    }

    public boolean isEmpty() {
        return snapshot().isEmpty();
    }

    public long tick() {
        return tick.get();
    }

    public void advance() {
        long now = tick.incrementAndGet();
        for (Bound bound : snapshot().values()) {
            bound.advanceTo(now);
        }
    }

    public String resolve(String source, long tick) {
        Objects.requireNonNull(source, "source");
        int start = source.indexOf(PREFIX);
        if (start < 0) {
            return source;
        }
        StringBuilder out = new StringBuilder(source.length());
        Map<String, Bound> current = snapshot();
        int cursor = 0;
        while (start >= 0) {
            int close = source.indexOf(SUFFIX, start + PREFIX.length());
            if (close < 0) {
                break;
            }
            String name = source.substring(start + PREFIX.length(), close);
            Bound bound = current.get(name);
            out.append(source, cursor, start);
            if (bound == null) {
                out.append(source, start, close + 1);
            } else {
                out.append(bound.frame(tick));
            }
            cursor = close + 1;
            start = source.indexOf(PREFIX, cursor);
        }
        out.append(source, cursor, source.length());
        return out.toString();
    }

    public void replace(List<AnimationDef> defs) {
        Map<String, Bound> replacement = bindAll(Objects.requireNonNull(defs, "defs"));
        tick.set(0L);
        animations.set(replacement);
    }

    private Map<String, Bound> bindAll(List<AnimationDef> defs) {
        Map<String, Bound> built = new LinkedHashMap<>();
        for (AnimationDef def : defs) {
            built.put(def.spec().name(), bind(def));
        }
        return Map.copyOf(built);
    }

    private Map<String, Bound> snapshot() {
        return Objects.requireNonNull(animations.get(), "animations");
    }

    private Bound bind(AnimationDef def) {
        AnimationSpec spec = def.spec();
        return switch (spec.type()) {
            case FRAMES -> new Bound(spec, null);
            case SCROLL -> new Bound(spec, scrolling(def));
            case GRADIENT -> new Bound(spec, gradient(def));
        };
    }

    private TextAnimator scrolling(AnimationDef def) {
        AnimationDef.Scroll params = def.scroll().orElseGet(() -> new AnimationDef.Scroll(16, " "));
        return ScrollingText.of(def.spec().frames().get(0), params.window(), params.separator());
    }

    private TextAnimator gradient(AnimationDef def) {
        AnimationDef.Gradient params =
                def.gradient().orElseThrow(() -> new IllegalStateException("gradient animation without stops"));
        List<TextColor> stops = new ArrayList<>(params.colors().size());
        for (String colour : params.colors()) {
            stops.add(colour(colour));
        }
        return GradientText.of(def.spec().frames().get(0), stops, params.steps());
    }

    private static TextColor colour(String raw) {
        String trimmed = raw.trim();
        TextColor hex = TextColor.fromHexString(trimmed.startsWith("#") ? trimmed : "#" + trimmed);
        if (hex != null) {
            return hex;
        }
        NamedTextColor named = NamedTextColor.NAMES.value(trimmed.toLowerCase(Locale.ROOT));
        return named != null ? named : NamedTextColor.WHITE;
    }

    private final class Bound {

        private final AnimationSpec spec;
        private final @Nullable TextAnimator animator;
        private long appliedStep;

        Bound(AnimationSpec spec, @Nullable TextAnimator animator) {
            this.spec = spec;
            this.animator = animator;
        }

        void advanceTo(long tick) {
            if (animator == null) {
                return;
            }
            long target = tick / spec.intervalTicks();
            if (target < appliedStep) {
                animator.reset();
                appliedStep = 0L;
            }
            while (appliedStep < target) {
                animator.advance();
                appliedStep++;
            }
        }

        String frame(long tick) {
            if (animator == null) {
                return spec.frameAt(tick);
            }
            return miniMessage.serialize(animator.frame());
        }
    }
}
