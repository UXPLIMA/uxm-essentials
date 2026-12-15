package com.uxplima.uxmessentials.communication.adapter.outbound;

import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record ChatMeta(String prefix, String suffix, Optional<String> primaryGroup) {

    private static final ChatMeta EMPTY = new ChatMeta("", "", Optional.empty());

    public ChatMeta {
        Objects.requireNonNull(prefix, "prefix");
        Objects.requireNonNull(suffix, "suffix");
        Objects.requireNonNull(primaryGroup, "primaryGroup");
    }

    public static ChatMeta empty() {
        return EMPTY;
    }
}
