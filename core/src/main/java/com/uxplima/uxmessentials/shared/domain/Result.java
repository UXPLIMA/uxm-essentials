package com.uxplima.uxmessentials.shared.domain;

import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

public sealed interface Result<T, E> permits Result.Ok, Result.Err {

    static <T, E> Result<T, E> ok(T value) {
        return new Ok<>(Objects.requireNonNull(value, "value"));
    }

    static <E> Result<Unit, E> ok() {
        return new Ok<>(Unit.INSTANCE);
    }

    static <T, E> Result<T, E> err(E error) {
        return new Err<>(Objects.requireNonNull(error, "error"));
    }

    boolean isOk();

    default boolean isErr() {
        return !isOk();
    }

    T orElseThrow();

    E errorOrThrow();

    Optional<T> asValue();

    Optional<E> asError();

    <U> Result<U, E> map(Function<? super T, ? extends U> mapper);

    <F> Result<T, F> mapErr(Function<? super E, ? extends F> mapper);

    record Ok<T, E>(T value) implements Result<T, E> {

        public Ok {
            Objects.requireNonNull(value, "value");
        }

        @Override
        public boolean isOk() {
            return true;
        }

        @Override
        public T orElseThrow() {
            return value;
        }

        @Override
        public E errorOrThrow() {
            throw new NoSuchElementException("result is ok, not err");
        }

        @Override
        public Optional<T> asValue() {
            return Optional.of(value);
        }

        @Override
        public Optional<E> asError() {
            return Optional.empty();
        }

        @Override
        public <U> Result<U, E> map(Function<? super T, ? extends U> mapper) {
            return Result.ok(mapper.apply(value));
        }

        @Override
        @SuppressWarnings("unchecked")
        public <F> Result<T, F> mapErr(Function<? super E, ? extends F> mapper) {
            return (Result<T, F>) this;
        }
    }

    record Err<T, E>(E error) implements Result<T, E> {

        public Err {
            Objects.requireNonNull(error, "error");
        }

        @Override
        public boolean isOk() {
            return false;
        }

        @Override
        public T orElseThrow() {
            throw new NoSuchElementException("result is err, not ok");
        }

        @Override
        public E errorOrThrow() {
            return error;
        }

        @Override
        public Optional<T> asValue() {
            return Optional.empty();
        }

        @Override
        public Optional<E> asError() {
            return Optional.of(error);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <U> Result<U, E> map(Function<? super T, ? extends U> mapper) {
            return (Result<U, E>) this;
        }

        @Override
        public <F> Result<T, F> mapErr(Function<? super E, ? extends F> mapper) {
            return Result.err(mapper.apply(error));
        }
    }

    default @Nullable E errorOrNull() {
        return asError().orElse(null);
    }
}
