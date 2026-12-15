package com.uxplima.uxmessentials.security.domain;

import java.security.SecureRandom;

public final class SecretGenerator {

    private static final int SECRET_BYTES = 20;

    private final SecureRandom random;

    public SecretGenerator() {
        this(new SecureRandom());
    }

    public SecretGenerator(SecureRandom random) {
        this.random = java.util.Objects.requireNonNull(random, "random");
    }

    public TwoFactorSecret generate() {
        byte[] bytes = new byte[SECRET_BYTES];
        random.nextBytes(bytes);
        return new TwoFactorSecret(Base32.encode(bytes));
    }
}
