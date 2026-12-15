package com.uxplima.uxmessentials.redis;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.network.BusTransport;
import com.uxplima.uxmlib.redis.RedisBus;

public final class RedisBusTransportAdapter implements BusTransport {

    private static final long PUBLISH_WARN_INTERVAL_MS = 60_000L;

    private final RedisBus channel;
    private final String channelName;
    private final Logger log;

    private final AtomicLong lastPublishWarnAt = new AtomicLong(0L);

    private volatile boolean running;

    public RedisBusTransportAdapter(RedisBus channel, String channelName, Logger log) {
        this.channel = Objects.requireNonNull(channel, "channel");
        this.channelName = Objects.requireNonNull(channelName, "channelName");
        this.log = Objects.requireNonNull(log, "log");
        if (channelName.isBlank()) {
            throw new IllegalArgumentException("channelName must not be blank");
        }
    }

    @Override
    public void start(Consumer<byte[]> onFrame) {
        Objects.requireNonNull(onFrame, "onFrame");
        if (running) {
            return;
        }
        running = true;
        channel.subscribe(channelName, onFrame);
    }

    @Override
    public void send(byte[] frame) {
        Objects.requireNonNull(frame, "frame");
        if (!running) {
            return;
        }
        try {
            channel.publish(channelName, frame.clone());
        } catch (RuntimeException publishFailed) {
            warnRateLimited(publishFailed);
        }
    }

    @Override
    public void stop() {
        running = false;
        channel.close();
    }

    @Override
    public boolean healthy() {
        return running && channel.healthy();
    }

    private void warnRateLimited(RuntimeException cause) {
        long now = System.currentTimeMillis();
        long previous = lastPublishWarnAt.get();
        if (now - previous >= PUBLISH_WARN_INTERVAL_MS && lastPublishWarnAt.compareAndSet(previous, now)) {
            log.warn("redis bus transport failed to publish a frame to {}: {}", channelName, cause);
        }
    }
}
