package com.uxplima.uxmessentials.communication.adapter.outbound;

import java.util.concurrent.ThreadLocalRandom;

import com.uxplima.uxmessentials.communication.application.port.RandomSource;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ThreadLocalRandomSource implements RandomSource {

    @Override
    public int nextBounded(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("bound must be positive: " + bound);
        }
        return ThreadLocalRandom.current().nextInt(bound);
    }
}
