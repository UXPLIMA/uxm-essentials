package com.uxplima.uxmessentials.worlds.domain;

import java.util.Objects;
import java.util.regex.Pattern;

public record BackupId(String value) {

    private static final Pattern VALID = Pattern.compile("[A-Za-z0-9._-]+");

    public BackupId {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("backup id must not be blank");
        }
        if (value.equals(".") || value.equals("..")) {
            throw new IllegalArgumentException("backup id must not be a traversal segment: " + value);
        }
        if (!VALID.matcher(value).matches()) {
            throw new IllegalArgumentException("backup id must match " + VALID.pattern() + ": " + value);
        }
    }

    public static BackupId of(String value) {
        return new BackupId(value);
    }
}
