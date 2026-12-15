package com.uxplima.uxmessentials.economy.application;

import java.util.Objects;
import java.util.function.Supplier;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UncountedMoney {

    private static final ScopedValue<Boolean> UNCOUNTED = ScopedValue.newInstance();

    private UncountedMoney() {}

    public static <T> T call(Supplier<T> move) {
        Objects.requireNonNull(move, "move");
        return ScopedValue.where(UNCOUNTED, Boolean.TRUE).call(move::get);
    }

    public static boolean counted() {
        return !UNCOUNTED.isBound();
    }
}
