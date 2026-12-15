package com.uxplima.uxmessentials.shared.domain;

import java.util.Objects;
import java.util.Optional;

public record Version(int major, int minor, int patch) implements Comparable<Version> {

    public Version {
        if (major < 0 || minor < 0 || patch < 0) {
            throw new IllegalArgumentException("version components must be non-negative");
        }
    }

    public static Optional<Version> parse(String raw) {
        Objects.requireNonNull(raw, "raw");
        String trimmed = raw.strip();
        if (trimmed.startsWith("v") || trimmed.startsWith("V")) {
            trimmed = trimmed.substring(1);
        }
        String core = stripSuffix(trimmed);
        if (core.isEmpty()) {
            return Optional.empty();
        }
        String[] parts = core.split("\\.", -1);
        return component(parts, 0)
                .flatMap(maj ->
                        component(parts, 1).flatMap(min -> component(parts, 2).map(pat -> new Version(maj, min, pat))));
    }

    private static String stripSuffix(String value) {
        int cut = value.length();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '-' || c == '+') {
                cut = i;
                break;
            }
        }
        return value.substring(0, cut);
    }

    private static Optional<Integer> component(String[] parts, int index) {
        if (index >= parts.length) {
            return Optional.of(0);
        }
        String part = parts[index];
        if (part.isEmpty()) {
            return index == 0 ? Optional.empty() : Optional.of(0);
        }
        if (!isAllDigits(part)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Integer.parseInt(part));
        } catch (NumberFormatException overflow) {
            return Optional.empty();
        }
    }

    private static boolean isAllDigits(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    public boolean isNewerThan(Version other) {
        Objects.requireNonNull(other, "other");
        return compareTo(other) > 0;
    }

    @Override
    public int compareTo(Version other) {
        Objects.requireNonNull(other, "other");
        int byMajor = Integer.compare(major, other.major);
        if (byMajor != 0) {
            return byMajor;
        }
        int byMinor = Integer.compare(minor, other.minor);
        if (byMinor != 0) {
            return byMinor;
        }
        return Integer.compare(patch, other.patch);
    }

    @Override
    public String toString() {
        return major + "." + minor + "." + patch;
    }
}
