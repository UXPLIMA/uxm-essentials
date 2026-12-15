package com.uxplima.uxmessentials.security.domain;

import java.util.Locale;
import java.util.Objects;

public record TwoFactorSecret(String value) {

    public TwoFactorSecret {
        Objects.requireNonNull(value, "value");
        String normalised = value.replace(" ", "").replace("=", "").toUpperCase(Locale.ROOT);
        if (normalised.isBlank()) {
            throw new IllegalArgumentException("a two-factor secret must not be blank");
        }
        Base32.decode(normalised);
        value = normalised;
    }

    public byte[] keyBytes() {
        return Base32.decode(value);
    }

    @Override
    public String toString() {
        return "TwoFactorSecret[***]";
    }
}
