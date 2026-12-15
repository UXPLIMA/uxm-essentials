package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.UnaryOperator;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlaceholderShield {

    static final char BREAK = '\u200C';

    static final char HIDDEN = '\uFDD0';

    private static final String MARKED = "%" + BREAK;

    private PlaceholderShield() {}

    public static String shield(String value) {
        Objects.requireNonNull(value, "value");
        String kept = value.indexOf(HIDDEN) < 0 ? value : value.replace(String.valueOf(HIDDEN), "");
        int start = 0;
        while (start < kept.length() && kept.charAt(start) == BREAK) {
            start++;
        }
        if (kept.indexOf('%', start) < 0) {
            return start == 0 ? kept : kept.substring(start);
        }
        StringBuilder shielded = new StringBuilder(kept.length() + 4);
        for (int i = start; i < kept.length(); i++) {
            char character = kept.charAt(i);
            shielded.append(character);
            boolean markedAlready = i + 1 < kept.length() && kept.charAt(i + 1) == BREAK;
            if (character == '%' && !markedAlready) {
                shielded.append(BREAK);
            }
        }
        return shielded.toString();
    }

    public static UnaryOperator<String> around(UnaryOperator<String> fill) {
        Objects.requireNonNull(fill, "fill");
        return text -> {
            if (!text.contains(MARKED)) {
                return fill.apply(text);
            }
            String token = HIDDEN + Long.toHexString(ThreadLocalRandom.current().nextLong()) + HIDDEN;
            return fill.apply(text.replace(MARKED, token)).replace(token, MARKED);
        };
    }

    public static String withoutValues(String text) {
        Objects.requireNonNull(text, "text");
        return text.contains(MARKED) ? text.replace(MARKED, "") : text;
    }

    public static String unshield(String text) {
        Objects.requireNonNull(text, "text");
        return text.contains(MARKED) ? text.replace(MARKED, "%") : text;
    }

    public static boolean marked(String text) {
        Objects.requireNonNull(text, "text");
        return text.contains(MARKED);
    }
}
