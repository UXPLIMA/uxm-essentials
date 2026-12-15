package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.Objects;
import java.util.OptionalLong;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.network.FrameSeal;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class RefusedFrameReport {

    static final long INTERVAL_MILLIS = 60_000L;

    private static final long NEVER = Long.MIN_VALUE;

    private final Logger log;
    private final LongSupplier millis;
    private final AtomicLong refused = new AtomicLong();
    private final AtomicLong lastRefused = new AtomicLong(NEVER);
    private final AtomicLong lastReport = new AtomicLong(NEVER);

    RefusedFrameReport(Logger log, LongSupplier millis) {
        this.log = Objects.requireNonNull(log, "log");
        this.millis = Objects.requireNonNull(millis, "millis");
    }

    void refused(FrameSeal.Check why) {
        Objects.requireNonNull(why, "why");
        long count = refused.incrementAndGet();
        long now = millis.getAsLong();
        lastRefused.set(now);
        long last = lastReport.get();
        boolean due = last == NEVER || now - last >= INTERVAL_MILLIS;
        if (!due || !lastReport.compareAndSet(last, now)) {
            return;
        }
        if (why == FrameSeal.Check.CLOCK) {
            log.warn(
                    "refused a bus frame on the proxy channel signed more than {}s away from this server's clock ({}"
                            + " refused so far). Keep the clocks of every backend in time; a frame replayed later"
                            + " looks the same",
                    String.valueOf(FrameSeal.CLOCK_TOLERANCE.toSeconds()),
                    String.valueOf(count));
        } else {
            log.warn(
                    "refused a bus frame on the proxy channel that is not signed with this server's network.bus.secret"
                            + " ({} refused so far). Give every backend the same secret and the same release; a"
                            + " player's client sending forged frames looks the same",
                    String.valueOf(count));
        }
    }

    long count() {
        return refused.get();
    }

    OptionalLong last() {
        long last = lastRefused.get();
        return last == NEVER ? OptionalLong.empty() : OptionalLong.of(last);
    }

    void reset() {
        refused.set(0);
        lastRefused.set(NEVER);
        lastReport.set(NEVER);
    }
}
