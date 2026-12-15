package com.uxplima.uxmessentials.api.action;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class UxmResult<T> {

    private final @Nullable T value;
    private final Optional<UxmFailure> failure;

    private UxmResult(@Nullable T value, Optional<UxmFailure> failure) {
        this.value = value;
        this.failure = failure;
    }

    public static <T> UxmResult<T> ok(T value) {
        return new UxmResult<>(Objects.requireNonNull(value, "value"), Optional.empty());
    }

    public static <T> UxmResult<T> failed(UxmFailure failure) {
        return new UxmResult<>(null, Optional.of(Objects.requireNonNull(failure, "failure")));
    }

    public static <T> UxmResult<T> failed(String code, String message) {
        return failed(UxmFailure.of(code, message));
    }

    public boolean succeeded() {
        return value != null;
    }

    public Optional<T> value() {
        return Optional.ofNullable(value);
    }

    public Optional<UxmFailure> failure() {
        return failure;
    }

    public T valueOrThrow() {
        if (value == null) {
            throw new IllegalStateException(
                    "the action failed: " + failureOrThrow().message());
        }
        return value;
    }

    public UxmFailure failureOrThrow() {
        return failure.orElseThrow(() -> new IllegalStateException("the action succeeded, so there is no failure"));
    }

    public void ifFailed(Consumer<UxmFailure> handler) {
        failure.ifPresent(Objects.requireNonNull(handler, "handler"));
    }

    public UxmOutcome asOutcome() {
        return failure.map(UxmOutcome::failed).orElseGet(UxmOutcome::ok);
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof UxmResult<?> result
                && Objects.equals(value, result.value)
                && failure.equals(result.failure);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value, failure);
    }

    @Override
    public String toString() {
        return value != null ? "UxmResult[ok " + value + "]" : "UxmResult[failed " + failure.orElseThrow() + "]";
    }
}
