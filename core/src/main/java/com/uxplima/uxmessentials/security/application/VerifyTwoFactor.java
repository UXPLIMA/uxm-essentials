package com.uxplima.uxmessentials.security.application;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.security.application.port.TwoFactorRegistration;
import com.uxplima.uxmessentials.security.application.port.TwoFactorRepository;
import com.uxplima.uxmessentials.security.domain.TotpCode;
import com.uxplima.uxmessentials.security.domain.TwoFactorSecret;
import org.jspecify.annotations.Nullable;

public final class VerifyTwoFactor {

    private final TwoFactorRepository repository;
    private final int codeWindow;

    public VerifyTwoFactor(TwoFactorRepository repository, int codeWindow) {
        this.repository = Objects.requireNonNull(repository, "repository");
        if (codeWindow < 0) {
            throw new IllegalArgumentException("codeWindow must not be negative: " + codeWindow);
        }
        this.codeWindow = codeWindow;
    }

    public VerifyResult verify(UUID playerId, String candidate, Instant now) {
        return prepare(playerId).verify(candidate, now);
    }

    public Prepared prepare(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        TwoFactorRegistration registration = repository.find(playerId).orElse(null);
        if (registration == null || !registration.hasAnyFactor()) {
            return new Prepared(playerId, null, TwoFactorRepository.PinCheck.NONE);
        }
        TwoFactorRepository.PinCheck pin =
                registration.pinSet() ? repository.pinCheck(playerId) : TwoFactorRepository.PinCheck.NONE;
        return new Prepared(playerId, registration, pin);
    }

    public final class Prepared {

        private final UUID playerId;
        private final @Nullable TwoFactorRegistration registration;
        private final TwoFactorRepository.PinCheck pin;

        private Prepared(
                UUID playerId, @Nullable TwoFactorRegistration registration, TwoFactorRepository.PinCheck pin) {
            this.playerId = playerId;
            this.registration = registration;
            this.pin = pin;
        }

        public VerifyResult verify(String candidate, Instant now) {
            Objects.requireNonNull(candidate, "candidate");
            Objects.requireNonNull(now, "now");
            TwoFactorRegistration held = registration;
            if (held == null) {
                return VerifyResult.NOT_ENROLLED;
            }
            return proves(held, candidate, now) ? VerifyResult.SUCCESS : VerifyResult.INVALID;
        }

        private boolean proves(TwoFactorRegistration held, String candidate, Instant now) {
            TwoFactorSecret secret = held.secret();
            if (secret != null) {
                long step = TotpCode.matchingStep(secret, candidate, now, codeWindow);
                // A step already spent is a replay, not a proof. It falls through to the PIN check rather than failing
                if (step != TotpCode.NO_STEP && step > held.lastTotpStep()) {
                    repository.recordTotpStep(playerId, step);
                    return true;
                }
            }
            return pin.matches(candidate);
        }
    }
}
