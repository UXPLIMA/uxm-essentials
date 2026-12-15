package com.uxplima.uxmessentials.security.domain;

import java.util.Objects;
import java.util.Set;

public record PinPolicy(int minLength, int maxLength, Set<String> blocked) {

    public PinPolicy {
        if (minLength < 1) {
            throw new IllegalArgumentException("pin min-length must be at least 1: " + minLength);
        }
        if (maxLength < minLength) {
            throw new IllegalArgumentException(
                    "pin max-length (" + maxLength + ") must be at least min-length (" + minLength + ")");
        }
        Objects.requireNonNull(blocked, "blocked");
        blocked = Set.copyOf(blocked);
    }

    public PinPolicy(int minLength, int maxLength) {
        this(minLength, maxLength, Set.of());
    }

    public PinValidation validate(String candidate) {
        Objects.requireNonNull(candidate, "candidate");
        if (!isAllDigits(candidate)) {
            return PinValidation.NOT_NUMERIC;
        }
        if (candidate.length() < minLength) {
            return PinValidation.TOO_SHORT;
        }
        if (candidate.length() > maxLength) {
            return PinValidation.TOO_LONG;
        }
        if (blocked.contains(candidate)) {
            return PinValidation.BLOCKED;
        }
        return PinValidation.OK;
    }

    private static boolean isAllDigits(String candidate) {
        if (candidate.isEmpty()) {
            return false;
        }
        for (int i = 0; i < candidate.length(); i++) {
            char c = candidate.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }
}
