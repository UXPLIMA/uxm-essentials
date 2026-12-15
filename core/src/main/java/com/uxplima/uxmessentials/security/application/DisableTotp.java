package com.uxplima.uxmessentials.security.application;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.security.application.port.TwoFactorRegistration;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRepository;
import com.uxplima.uxmessentials.security.domain.TotpCode;
import com.uxplima.uxmessentials.security.domain.TwoFactorSecret;

public final class DisableTotp {

    private final TwoFactorRepository repository;
    private final AttemptLimiter limiter;
    private final int codeWindow;

    public DisableTotp(TwoFactorRepository repository, AttemptLimiter limiter, int codeWindow) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.limiter = Objects.requireNonNull(limiter, "limiter");
        if (codeWindow < 0) {
            throw new IllegalArgumentException("codeWindow must not be negative: " + codeWindow);
        }
        this.codeWindow = codeWindow;
    }

    public DisableResult disable(UUID playerId, String code, Instant now) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(now, "now");
        TwoFactorRegistration registration = repository.find(playerId).orElse(null);
        TwoFactorSecret secret = registration == null ? null : registration.secret();
        if (secret == null) {
            return limiter.isLockedOut(playerId, now) ? DisableResult.LOCKED_OUT : DisableResult.NOT_ENROLLED;
        }
        AttemptLimiter.Checked checked =
                limiter.check(playerId, now, () -> () -> TotpCode.verify(secret, code, now, codeWindow));
        switch (checked.verdict()) {
            case PASSED -> {}
            case WRONG -> {
                return DisableResult.INVALID_CODE;
            }
            case LOCKED_NOW, ALREADY_LOCKED -> {
                return DisableResult.LOCKED_OUT;
            }
            case BUSY -> {
                return DisableResult.BUSY;
            }
        }
        repository.clearTotp(playerId);
        return DisableResult.DISABLED;
    }
}
