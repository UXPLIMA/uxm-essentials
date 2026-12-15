package com.uxplima.uxmessentials.communication.domain;

import java.util.Objects;

public final class LegacyChatCodes {

    private static final char SECTION = '\u00A7';

    private static final char AMPERSAND = '&';

    private LegacyChatCodes() {}

    public static boolean containsLegacyCodes(String text) {
        Objects.requireNonNull(text, "text");
        for (int i = 0; i < text.length() - 1; i++) {
            char marker = text.charAt(i);
            if ((marker == AMPERSAND || marker == SECTION) && isCodeChar(text.charAt(i + 1))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isCodeChar(char c) {
        char lower = Character.toLowerCase(c);
        return (lower >= '0' && lower <= '9')
                || (lower >= 'a' && lower <= 'f')
                || (lower >= 'k' && lower <= 'o')
                || lower == 'r'
                || lower == 'x';
    }
}
