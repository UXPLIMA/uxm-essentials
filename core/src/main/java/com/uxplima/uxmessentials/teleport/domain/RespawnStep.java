package com.uxplima.uxmessentials.teleport.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public record RespawnStep(RespawnStepKind kind, @Nullable String argument) {

    public RespawnStep {
        Objects.requireNonNull(kind, "kind");
        if (kind == RespawnStepKind.WARP && (argument == null || argument.isBlank())) {
            throw new IllegalArgumentException("a warp respawn step requires a warp name");
        }
    }

    public static RespawnStep of(RespawnStepKind kind) {
        return new RespawnStep(kind, null);
    }

    public static RespawnStep warp(String warpName) {
        return new RespawnStep(RespawnStepKind.WARP, warpName);
    }

    public static Optional<RespawnStep> parse(String token) {
        Objects.requireNonNull(token, "token");
        String trimmed = token.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) {
            return Optional.empty();
        }
        int colon = trimmed.indexOf(':');
        String head = colon < 0 ? trimmed : trimmed.substring(0, colon);
        String tail = colon < 0 ? null : trimmed.substring(colon + 1);
        return parseHead(head, tail);
    }

    private static Optional<RespawnStep> parseHead(String head, @Nullable String tail) {
        return switch (head) {
            case "tpr", "rtp" -> Optional.of(of(RespawnStepKind.RANDOM));
            case "spawn" -> Optional.of(of(RespawnStepKind.SPAWN));
            case "home" -> Optional.of(of(RespawnStepKind.HOME));
            case "bed" -> Optional.of(of(RespawnStepKind.BED));
            case "anchor" -> Optional.of(of(RespawnStepKind.ANCHOR));
            case "warp" -> tail == null || tail.isBlank() ? Optional.empty() : Optional.of(warp(tail));
            default -> Optional.empty();
        };
    }

    public Optional<String> argumentValue() {
        return Optional.ofNullable(argument);
    }
}
