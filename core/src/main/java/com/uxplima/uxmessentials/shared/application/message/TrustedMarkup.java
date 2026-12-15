package com.uxplima.uxmessentials.shared.application.message;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

public final class TrustedMarkup {

    private static final char EDGE = '\uFDD1';

    private static final String TOKEN = EDGE + HexFormat.of().formatHex(nonce()) + EDGE;

    private static final Pattern ANY_TOKEN = Pattern.compile(EDGE + "[0-9a-f]{32}" + EDGE);

    private TrustedMarkup() {}

    public static String of(String markup) {
        Objects.requireNonNull(markup, "markup");
        return markup.startsWith(TOKEN) ? markup : TOKEN + markup;
    }

    public static Optional<String> markup(String value) {
        Objects.requireNonNull(value, "value");
        return value.startsWith(TOKEN) ? Optional.of(strip(value.substring(TOKEN.length()))) : Optional.empty();
    }

    public static String strip(String text) {
        Objects.requireNonNull(text, "text");
        if (text.indexOf(EDGE) < 0) {
            return text;
        }
        return ANY_TOKEN.matcher(text).replaceAll("").replace(String.valueOf(EDGE), "");
    }

    private static byte[] nonce() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return bytes;
    }
}
