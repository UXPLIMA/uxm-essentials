package com.uxplima.uxmessentials.communication.application;

import java.util.Objects;
import java.util.Optional;

public record ResolvedMessage(Optional<String> template, boolean suppressVanilla) {

    public ResolvedMessage {
        Objects.requireNonNull(template, "template");
    }

    public static ResolvedMessage render(String template) {
        return new ResolvedMessage(Optional.of(Objects.requireNonNull(template, "template")), true);
    }

    public static ResolvedMessage suppress() {
        return new ResolvedMessage(Optional.empty(), true);
    }

    public static ResolvedMessage keepVanilla() {
        return new ResolvedMessage(Optional.empty(), false);
    }

    public boolean hasTemplate() {
        return template.isPresent();
    }
}
