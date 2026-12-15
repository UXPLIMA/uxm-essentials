package com.uxplima.uxmessentials.communication.domain;

import java.util.OptionalInt;
import java.util.function.IntUnaryOperator;

public record AnnouncerCursor(OptionalInt last) {

    public static AnnouncerCursor start() {
        return new AnnouncerCursor(OptionalInt.empty());
    }

    public Selection advance(int count, Ordering ordering, IntUnaryOperator randomBound) {
        if (count <= 0) {
            throw new IllegalArgumentException("cannot advance over an empty selection set");
        }
        if (count == 1) {
            return select(0);
        }
        return ordering == Ordering.SEQUENTIAL ? nextSequential(count) : nextRandom(count, randomBound);
    }

    private Selection nextSequential(int count) {
        int next = last.isPresent() ? (last.getAsInt() + 1) % count : 0;
        return select(next);
    }

    private Selection nextRandom(int count, IntUnaryOperator randomBound) {
        int drawn = randomBound.applyAsInt(count);
        if (last.isPresent() && drawn == last.getAsInt()) {
            drawn = (drawn + 1) % count;
        }
        return select(drawn);
    }

    private Selection select(int index) {
        return new Selection(index, new AnnouncerCursor(OptionalInt.of(index)));
    }

    public record Selection(int index, AnnouncerCursor cursor) {}
}
