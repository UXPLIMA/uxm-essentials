package com.uxplima.uxmessentials.worlds.domain;

import java.util.Objects;
import java.util.Optional;

public final class DimensionNames {

    private static final String MINECRAFT = "minecraft";

    private DimensionNames() {}

    public static Optional<DimensionKey> parse(String raw) {
        Objects.requireNonNull(raw, "raw");
        if (raw.indexOf(':') < 0) {
            return Optional.empty();
        }
        if (raw.indexOf('/') >= 0) {
            return Optional.empty();
        }
        try {
            return Optional.of(DimensionKey.of(raw));
        } catch (IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }

    public static String worldName(DimensionKey key, String levelName) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(levelName, "levelName");
        String path = path(key);
        if (!MINECRAFT.equals(namespace(key))) {
            return namespace(key) + "_" + path;
        }
        return switch (path) {
            case "overworld" -> levelName;
            case "the_nether" -> levelName + "_nether";
            case "the_end" -> levelName + "_the_end";
            default -> path;
        };
    }

    public static WorldEnvironment environment(String path) {
        Objects.requireNonNull(path, "path");
        return switch (path) {
            case "the_nether" -> WorldEnvironment.NETHER;
            case "the_end" -> WorldEnvironment.THE_END;
            default -> WorldEnvironment.NORMAL;
        };
    }

    public static String namespace(DimensionKey key) {
        return key.value().substring(0, key.value().indexOf(':'));
    }

    public static String path(DimensionKey key) {
        return key.value().substring(key.value().indexOf(':') + 1);
    }
}
