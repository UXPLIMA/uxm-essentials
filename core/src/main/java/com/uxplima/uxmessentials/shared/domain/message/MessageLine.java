package com.uxplima.uxmessentials.shared.domain.message;

import java.util.Map;
import java.util.Objects;

public record MessageLine(MessageKey key, Map<String, String> args) {

    public MessageLine {
        Objects.requireNonNull(key, "key");
        args = Map.copyOf(Objects.requireNonNull(args, "args"));
    }
}
