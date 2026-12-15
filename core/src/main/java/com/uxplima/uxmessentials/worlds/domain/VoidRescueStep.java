package com.uxplima.uxmessentials.worlds.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public record VoidRescueStep(
        VoidRescueStepKind kind,
        @Nullable String argument,
        @Nullable RescuePoint point) {

    public VoidRescueStep {
        Objects.requireNonNull(kind, "kind");
        if (kind == VoidRescueStepKind.WARP && (argument == null || argument.isBlank())) {
            throw new IllegalArgumentException("a warp rescue step requires a warp name");
        }
        if (kind == VoidRescueStepKind.AT && point == null) {
            throw new IllegalArgumentException("an at rescue step requires a point");
        }
    }

    public static VoidRescueStep spawn() {
        return new VoidRescueStep(VoidRescueStepKind.SPAWN, null, null);
    }

    public static VoidRescueStep warp(String warpName) {
        return new VoidRescueStep(VoidRescueStepKind.WARP, warpName, null);
    }

    public static VoidRescueStep at(RescuePoint point) {
        return new VoidRescueStep(VoidRescueStepKind.AT, null, point);
    }

    public static Optional<VoidRescueStep> parse(String token) {
        Objects.requireNonNull(token, "token");
        String trimmed = token.strip();
        if (trimmed.isEmpty()) {
            return Optional.empty();
        }
        int colon = trimmed.indexOf(':');
        String head = (colon < 0 ? trimmed : trimmed.substring(0, colon)).toLowerCase(Locale.ROOT);
        String tail = colon < 0 ? "" : trimmed.substring(colon + 1).strip();
        return switch (head) {
            case "spawn" -> colon < 0 ? Optional.of(spawn()) : Optional.empty();
            case "warp" -> tail.isEmpty() ? Optional.empty() : Optional.of(warp(tail));
            case "at" -> RescuePoint.parse(tail).map(VoidRescueStep::at);
            default -> Optional.empty();
        };
    }

    public String encode() {
        return switch (kind) {
            case SPAWN -> "spawn";
            case WARP -> "warp:" + Objects.requireNonNull(argument);
            case AT -> "at:" + Objects.requireNonNull(point).encode();
        };
    }

    public Optional<String> warpName() {
        return kind == VoidRescueStepKind.WARP ? Optional.ofNullable(argument) : Optional.empty();
    }

    public Optional<RescuePoint> rescuePoint() {
        return Optional.ofNullable(point);
    }
}
