package com.uxplima.uxmessentials.communication.domain;

import java.util.Map;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public record ChatFormatPolicy(
        boolean enabled,
        String defaultFormat,
        Map<String, String> groupFormats,
        boolean allowPlayerFormat,
        String nameHover,
        String nameClick) {

    private static final String VANILLA_FORMAT = "<prefix><display_name><suffix><gray>:</gray> <message>";

    public ChatFormatPolicy {
        Objects.requireNonNull(defaultFormat, "defaultFormat");
        if (defaultFormat.isBlank()) {
            throw new IllegalArgumentException("defaultFormat must not be blank");
        }
        groupFormats = Map.copyOf(Objects.requireNonNull(groupFormats, "groupFormats"));
        Objects.requireNonNull(nameHover, "nameHover");
        Objects.requireNonNull(nameClick, "nameClick");
    }

    public static ChatFormatPolicy disabled() {
        return new ChatFormatPolicy(false, VANILLA_FORMAT, Map.of(), false, "", "");
    }

    public String formatFor(@Nullable String group) {
        if (group == null || group.isBlank()) {
            return defaultFormat;
        }
        String direct = groupFormats.get(group);
        if (direct != null) {
            return direct;
        }
        for (Map.Entry<String, String> override : groupFormats.entrySet()) {
            if (override.getKey().equalsIgnoreCase(group)) {
                return override.getValue();
            }
        }
        return defaultFormat;
    }

    public static String vanillaFormat() {
        return VANILLA_FORMAT;
    }
}
