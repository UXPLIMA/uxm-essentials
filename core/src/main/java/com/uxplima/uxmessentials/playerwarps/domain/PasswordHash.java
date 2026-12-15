package com.uxplima.uxmessentials.playerwarps.domain;

import java.util.Objects;

public record PasswordHash(String algorithm, String salt, String hash) {

    public PasswordHash {
        algorithm = requireNonBlank(algorithm, "algorithm");
        salt = requireNonBlank(salt, "salt");
        hash = requireNonBlank(hash, "hash");
    }

    private static String requireNonBlank(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }

    @Override
    public String toString() {
        return "PasswordHash[algorithm=" + algorithm + ", salt=***, hash=***]";
    }
}
