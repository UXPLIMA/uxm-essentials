package com.uxplima.uxmessentials.economy.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.domain.TransferError;

public record PayOutcome(Kind kind, Optional<TransferError> error) {

    private static final PayOutcome SENT = new PayOutcome(Kind.SENT, Optional.empty());
    private static final PayOutcome STAGED = new PayOutcome(Kind.STAGED, Optional.empty());

    public PayOutcome {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(error, "error");
        if ((kind == Kind.REJECTED) != error.isPresent()) {
            throw new IllegalArgumentException("a rejection carries an error; a success carries none");
        }
    }

    public static PayOutcome sent() {
        return SENT;
    }

    public static PayOutcome staged() {
        return STAGED;
    }

    public static PayOutcome rejected(TransferError error) {
        return new PayOutcome(Kind.REJECTED, Optional.of(error));
    }

    public enum Kind {
        SENT,
        STAGED,
        REJECTED
    }
}
