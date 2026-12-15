package com.uxplima.uxmessentials.shared.domain.message;

import java.util.Locale;
import java.util.Objects;

public final class TypedText {

    private static final String LEGACY_CODES = "0123456789abcdefklmnorx#";

    private static final char NO_CODE = '\uff06';

    private TypedText() {}

    public static String withoutLegacyCodes(String typed) {
        Objects.requireNonNull(typed, "typed");
        StringBuilder kept = new StringBuilder(typed.length());
        for (int i = 0; i < typed.length(); i++) {
            char character = typed.charAt(i);
            boolean code = (character == '&' || character == '\u00a7')
                    && i + 1 < typed.length()
                    && LEGACY_CODES.indexOf(Character.toLowerCase(typed.charAt(i + 1))) >= 0;
            kept.append(code ? NO_CODE : character);
        }
        return kept.toString();
    }

    public static String asJsonString(String typed) {
        Objects.requireNonNull(typed, "typed");
        StringBuilder escaped = new StringBuilder(typed.length() + 8);
        for (int i = 0; i < typed.length(); i++) {
            char character = typed.charAt(i);
            switch (character) {
                case '"' -> escaped.append("\\\"");
                case '\'' -> escaped.append("\\u0027");
                case '\\' -> escaped.append("\\\\");
                default -> {
                    if (character < 0x20) {
                        escaped.append(String.format(Locale.ROOT, "\\u%04x", (int) character));
                    } else {
                        escaped.append(character);
                    }
                }
            }
        }
        return escaped.toString();
    }

    public static String asWords(String typed) {
        Objects.requireNonNull(typed, "typed");
        StringBuilder escaped = new StringBuilder(typed.length() + 8);
        for (int i = 0; i < typed.length(); i++) {
            char character = typed.charAt(i);
            if (character == '<' || character == '\\') {
                escaped.append('\\');
            }
            escaped.append(character);
        }
        return escaped.toString();
    }
}
