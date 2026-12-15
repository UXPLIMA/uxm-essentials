package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.network.BusChannel;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class OversizeFrameReport {

    static final long INTERVAL_MILLIS = 60_000L;

    private static final long NEVER = Long.MIN_VALUE;

    private final Logger log;
    private final LongSupplier millis;
    private final AtomicLong dropped = new AtomicLong();
    private final AtomicLong lastReport = new AtomicLong(NEVER);

    OversizeFrameReport(Logger log, LongSupplier millis) {
        this.log = Objects.requireNonNull(log, "log");
        this.millis = Objects.requireNonNull(millis, "millis");
    }

    void dropped(int bytes) {
        long count = dropped.incrementAndGet();
        long now = millis.getAsLong();
        long last = lastReport.get();
        boolean due = last == NEVER || now - last >= INTERVAL_MILLIS;
        if (due && lastReport.compareAndSet(last, now)) {
            log.warn(
                    "dropped a bus frame of {} bytes, over the {} byte plugin-messaging limit ({} dropped so far)",
                    String.valueOf(bytes),
                    String.valueOf(BusChannel.MAX_FRAME_BYTES),
                    String.valueOf(count));
        }
    }
}
