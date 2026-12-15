package com.uxplima.uxmessentials.shared.application.command;

import java.util.Objects;
import java.util.regex.Pattern;

public record CommandId(String value) {

    private static final Pattern VALID = Pattern.compile("[a-z][a-z0-9]*(:[a-z0-9][a-z0-9_-]*)?");

    public CommandId {
        Objects.requireNonNull(value, "value");
        if (!VALID.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "commandId must be lowercase letters/digits starting with a letter, optionally"
                            + " namespaced as <namespace>:<id>: " + value);
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
