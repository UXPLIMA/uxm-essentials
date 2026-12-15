package com.uxplima.uxmessentials.security.application;

import java.util.Objects;

import com.uxplima.uxmessentials.security.domain.SecretGenerator;
import com.uxplima.uxmessentials.security.domain.TotpUri;
import com.uxplima.uxmessentials.security.domain.TwoFactorSecret;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class BeginTotpEnrollment {

    private final SecretGenerator generator;
    private final PendingTotpEnrollments pending;
    private final String issuer;

    public BeginTotpEnrollment(SecretGenerator generator, PendingTotpEnrollments pending, String issuer) {
        this.generator = Objects.requireNonNull(generator, "generator");
        this.pending = Objects.requireNonNull(pending, "pending");
        this.issuer = Objects.requireNonNull(issuer, "issuer");
    }

    public EnrollmentChallenge begin(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        TwoFactorSecret secret = generator.generate();
        pending.store(player.uuid(), secret);
        return new EnrollmentChallenge(secret, TotpUri.build(issuer, player.name(), secret));
    }
}
