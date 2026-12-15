package com.uxplima.uxmessentials.security.application;

import java.util.Objects;

import com.uxplima.uxmessentials.security.domain.TwoFactorSecret;

public record EnrollmentChallenge(TwoFactorSecret secret, String otpauthUri) {

    public EnrollmentChallenge {
        Objects.requireNonNull(secret, "secret");
        Objects.requireNonNull(otpauthUri, "otpauthUri");
    }
}
