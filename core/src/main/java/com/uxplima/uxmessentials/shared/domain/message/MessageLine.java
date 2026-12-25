package com.uxplima.uxmessentials.shared.domain.message;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public record MessageLine(MessageKey key, Map<String, String> args) {

    public MessageLine {
        Objects.requireNonNull(key, "key");
        args = Map.copyOf(Objects.requireNonNull(args, "args"));
    }

    public static MessageLine of(MessageKey key, Object... values) {
        if (values.length % 2 != 0) {
            throw new IllegalArgumentException(key.key() + " was given a placeholder without a value");
        }
        Map<String, String> args = new HashMap<>();
        for (int i = 0; i < values.length; i += 2) {
            args.put(String.valueOf(values[i]), String.valueOf(values[i + 1]));
        }
        return new MessageLine(key, args);
    }
}
