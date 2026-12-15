package com.uxplima.uxmessentials.worlds.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class BuiltInGenerators {

    public static final String VOID = "void";
    public static final String FLAT = "flat";

    private static final String NAMESPACE = "uxmessentials:";

    private BuiltInGenerators() {}

    public static Optional<String> idOf(String generatorRef) {
        Objects.requireNonNull(generatorRef, "generatorRef");
        String lower = generatorRef.toLowerCase(Locale.ROOT);
        if (!lower.startsWith(NAMESPACE)) {
            return Optional.empty();
        }
        String id = lower.substring(NAMESPACE.length());
        return (id.equals(VOID) || id.equals(FLAT)) ? Optional.of(id) : Optional.empty();
    }

    public static GeneratorRef ref(String id) {
        Objects.requireNonNull(id, "id");
        return GeneratorRef.of("uxmEssentials:" + id);
    }
}
