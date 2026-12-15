package com.uxplima.uxmessentials.holograms.adapter.outbound;

import java.util.Locale;

import org.jspecify.annotations.NullMarked;

@NullMarked
final class HologramAnimations {

    private static final String PREFIX = "<anim:";
    private static final int TYPEWRITER_HOLD = 6;
    private static final String SCROLL_GAP = "   ";

    private HologramAnimations() {}

    static String expand(String source, int phase) {
        if (!source.startsWith(PREFIX)) {
            return source;
        }
        int close = source.indexOf('>');
        if (close < 0) {
            return source;
        }
        String type = source.substring(PREFIX.length(), close).strip().toLowerCase(Locale.ROOT);
        String text = source.substring(close + 1);
        int frame = Math.max(0, phase);
        return switch (type) {
            case "rainbow" -> "<rainbow:" + frame + ">" + text;
            case "typewriter" -> typewriter(text, frame);
            case "scroll" -> scroll(text, frame);
            default -> source;
        };
    }

    static String stripDirective(String source) {
        if (!source.startsWith(PREFIX)) {
            return source;
        }
        int close = source.indexOf('>');
        return close < 0 ? source : source.substring(close + 1);
    }

    private static String typewriter(String text, int phase) {
        if (text.isEmpty()) {
            return text;
        }
        int period = text.length() + TYPEWRITER_HOLD;
        int revealed = Math.min(phase % period, text.length());
        return text.substring(0, revealed);
    }

    private static String scroll(String text, int phase) {
        if (text.isEmpty()) {
            return text;
        }
        String marquee = text + SCROLL_GAP;
        int offset = phase % marquee.length();
        return marquee.substring(offset) + marquee.substring(0, offset);
    }
}
