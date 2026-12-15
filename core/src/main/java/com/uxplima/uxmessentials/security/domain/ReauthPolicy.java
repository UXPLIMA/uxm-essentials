package com.uxplima.uxmessentials.security.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

public record ReauthPolicy(Set<String> protectedCommands, Duration window) {

    public ReauthPolicy(Set<String> protectedCommands, Duration window) {
        Objects.requireNonNull(protectedCommands, "protectedCommands");
        Objects.requireNonNull(window, "window");
        if (window.isNegative()) {
            throw new IllegalArgumentException("re-auth window must not be negative: " + window);
        }
        this.protectedCommands = protectedCommands.stream()
                .map(ReauthPolicy::normalise)
                .filter(root -> !root.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        this.window = window;
    }

    public boolean isEmpty() {
        return protectedCommands.isEmpty();
    }

    public boolean isProtected(String commandRoot) {
        Objects.requireNonNull(commandRoot, "commandRoot");
        return protectedCommands.contains(normalise(commandRoot));
    }

    public Decision decide(String commandRoot, @Nullable Instant lastVerified, Instant now) {
        Objects.requireNonNull(commandRoot, "commandRoot");
        Objects.requireNonNull(now, "now");
        if (!isProtected(commandRoot)) {
            return Decision.ALLOW;
        }
        if (lastVerified != null && !now.isAfter(lastVerified.plus(window))) {
            return Decision.ALLOW;
        }
        return Decision.REQUIRE_REAUTH;
    }

    private static String normalise(String raw) {
        String root = raw.strip();
        if (root.startsWith("/")) {
            root = root.substring(1);
        }
        int space = root.indexOf(' ');
        if (space >= 0) {
            root = root.substring(0, space);
        }
        int colon = root.indexOf(':');
        if (colon >= 0) {
            root = root.substring(colon + 1);
        }
        return root.toLowerCase(Locale.ROOT);
    }

    public enum Decision {
        ALLOW,

        REQUIRE_REAUTH
    }
}
