package com.uxplima.uxmessentials.communication.adapter.outbound;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import com.uxplima.uxmessentials.communication.application.port.SequenceCounter;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AtomicSequenceCounter implements SequenceCounter {

    private final ConcurrentHashMap<String, AtomicLong> counters = new ConcurrentHashMap<>();

    @Override
    public int next(String channel) {
        Objects.requireNonNull(channel, "channel");
        long value =
                counters.computeIfAbsent(channel, ignored -> new AtomicLong()).getAndIncrement();
        return (int) (value & Integer.MAX_VALUE);
    }
}
