package com.uxplima.uxmessentials.shared.domain;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

public final class OfflineAccounts {

    private static final Pattern JAVA_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    private static final Pattern UUID_LITERAL = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}|[0-9a-fA-F]{32}");

    private OfflineAccounts() {}

    public static Optional<UUID> uuidOf(String name) {
        Objects.requireNonNull(name, "name");
        if (!JAVA_NAME.matcher(name).matches()) {
            return Optional.empty();
        }
        return Optional.of(UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8)));
    }

    public static Optional<UUID> uuidLiteral(String typed) {
        Objects.requireNonNull(typed, "typed");
        String text = typed.strip();
        if (!UUID_LITERAL.matcher(text).matches()) {
            return Optional.empty();
        }
        String dashed = text.length() == 32
                ? text.substring(0, 8) + "-" + text.substring(8, 12) + "-" + text.substring(12, 16) + "-"
                        + text.substring(16, 20) + "-" + text.substring(20)
                : text;
        return Optional.of(UUID.fromString(dashed));
    }
}
