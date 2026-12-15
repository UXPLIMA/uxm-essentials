package com.uxplima.uxmessentials.api.action;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record UxmOutcome(Optional<UxmFailure> failure) {

    private static final UxmOutcome OK = new UxmOutcome(Optional.empty());

    public UxmOutcome {
        Objects.requireNonNull(failure, "failure");
    }

    public static UxmOutcome ok() {
        return OK;
    }

    public static UxmOutcome failed(UxmFailure failure) {
        return new UxmOutcome(Optional.of(Objects.requireNonNull(failure, "failure")));
    }

    public static UxmOutcome failed(String code, String message) {
        return failed(UxmFailure.of(code, message));
    }

    public boolean succeeded() {
        return failure.isEmpty();
    }

    public void ifFailed(Consumer<UxmFailure> handler) {
        failure.ifPresent(Objects.requireNonNull(handler, "handler"));
    }

    public UxmFailure failureOrThrow() {
        return failure.orElseThrow(() -> new IllegalStateException("the action succeeded, so there is no failure"));
    }
}
