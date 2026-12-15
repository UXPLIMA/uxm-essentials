package com.uxplima.uxmessentials.api.action;

import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record UxmFailure(String code, String message) {

    public static final String CANCELLED = "cancelled";

    public static final String NOT_FOUND = "not-found";

    public static final String ALREADY_EXISTS = "already-exists";

    public static final String PLAYER_OFFLINE = "player-offline";

    public static final String INSUFFICIENT_FUNDS = "insufficient-funds";

    public static final String ALREADY_IN_STATE = "already-in-state";

    public static final String REFUSED = "refused";

    public static final String FAILED = "failed";

    public UxmFailure {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(message, "message");
    }

    public static UxmFailure of(String code, String message) {
        return new UxmFailure(code, message);
    }

    public boolean is(String candidate) {
        return code.equals(Objects.requireNonNull(candidate, "candidate"));
    }
}
