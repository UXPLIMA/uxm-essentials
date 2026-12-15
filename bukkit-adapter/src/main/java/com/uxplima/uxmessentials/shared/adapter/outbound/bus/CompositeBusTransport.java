package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.network.BusTransport;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CompositeBusTransport implements BusTransport {

    private final BusTransport velocity;
    private final BusTransport redis;

    public CompositeBusTransport(BusTransport velocity, BusTransport redis) {
        this.velocity = Objects.requireNonNull(velocity, "velocity");
        this.redis = Objects.requireNonNull(redis, "redis");
    }

    @Override
    public void start(Consumer<byte[]> onFrame) {
        Objects.requireNonNull(onFrame, "onFrame");
        velocity.start(onFrame);
        redis.start(onFrame);
    }

    @Override
    public void stop() {
        velocity.stop();
        redis.stop();
    }

    @Override
    public void send(byte[] frame) {
        Objects.requireNonNull(frame, "frame");
        velocity.send(frame);
        redis.send(frame);
    }

    @Override
    public boolean healthy() {
        return velocity.healthy() || redis.healthy();
    }
}
