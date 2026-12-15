package com.uxplima.uxmessentials.itemworld.domain;

import java.util.Locale;
import java.util.Objects;

public record ItemQuery(String namespace, String path) {

    private static final String DEFAULT_NAMESPACE = "minecraft";

    public ItemQuery {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(path, "path");
        if (!isValidSegment(namespace)) {
            throw new IllegalArgumentException("invalid item namespace: " + namespace);
        }
        if (!isValidSegment(path)) {
            throw new IllegalArgumentException("invalid item path: " + path);
        }
    }

    public static java.util.Optional<ItemQuery> parse(String raw) {
        if (raw == null) {
            return java.util.Optional.empty();
        }
        String trimmed = raw.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) {
            return java.util.Optional.empty();
        }
        int colon = trimmed.indexOf(':');
        String namespace = colon < 0 ? DEFAULT_NAMESPACE : trimmed.substring(0, colon);
        String path = colon < 0 ? trimmed : trimmed.substring(colon + 1);
        if (!isValidSegment(namespace) || !isValidSegment(path)) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(new ItemQuery(namespace, path));
    }

    public String asKey() {
        return namespace + ":" + path;
    }

    private static boolean isValidSegment(String segment) {
        if (segment.isEmpty()) {
            return false;
        }
        for (int i = 0; i < segment.length(); i++) {
            char c = segment.charAt(i);
            boolean ok =
                    (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '.' || c == '-' || c == '/';
            if (!ok) {
                return false;
            }
        }
        return true;
    }
}
