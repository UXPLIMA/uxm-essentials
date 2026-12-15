package com.uxplima.uxmessentials.shared.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record ArgumentSpec(
        String name, ArgType type, boolean greedy, boolean optional, Optional<Double> min, Optional<Double> max) {

    public ArgumentSpec {
        name = Objects.requireNonNull(name, "name").strip();
        if (name.isBlank()) {
            throw new IllegalArgumentException("command argument name must not be blank");
        }
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(min, "min");
        Objects.requireNonNull(max, "max");
    }

    public ArgumentSpec(String name, ArgType type, boolean greedy) {
        this(name, type, greedy, false, Optional.empty(), Optional.empty());
    }

    public ArgumentSpec(String name, ArgType type) {
        this(name, type, false);
    }

    public enum ArgType {
        STRING,
        INT,
        DOUBLE,
        BOOL,
        MATERIAL,
        WORLD,
        ONLINE_PLAYER,
        PLAYER;

        public static Optional<ArgType> parse(@Nullable String raw) {
            if (raw == null) {
                return Optional.empty();
            }
            String key = raw.strip().toLowerCase(Locale.ROOT).replace('_', '-').replace(' ', '-');
            return switch (key) {
                case "string", "word", "text" -> Optional.of(STRING);
                case "int", "integer" -> Optional.of(INT);
                case "double", "decimal", "number" -> Optional.of(DOUBLE);
                case "bool", "boolean" -> Optional.of(BOOL);
                case "material", "item" -> Optional.of(MATERIAL);
                case "world" -> Optional.of(WORLD);
                case "online-player", "player-online" -> Optional.of(ONLINE_PLAYER);
                case "player", "offline-player", "any-player" -> Optional.of(PLAYER);
                default -> Optional.empty();
            };
        }
    }
}
