package com.uxplima.uxmessentials.vanish.domain;

public record VanishLevel(int level) {

    public static final int MIN_LEVEL = 1;

    public static final VanishLevel DEFAULT = new VanishLevel(MIN_LEVEL);

    public VanishLevel {
        if (level < MIN_LEVEL) {
            throw new IllegalArgumentException("level must be >= " + MIN_LEVEL + ": " + level);
        }
    }

    public static VanishLevel of(int level) {
        return new VanishLevel(Math.max(level, MIN_LEVEL));
    }
}
