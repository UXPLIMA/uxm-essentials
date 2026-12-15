package com.uxplima.uxmessentials.teleport.adapter.outbound;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class LandedHop {

    private LandedHop() {}

    static void report(Scheduler scheduler, Logger log, PlayerRef who, Runnable arrival, Runnable landed) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(log, "log");
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(arrival, "arrival");
        Objects.requireNonNull(landed, "landed");
        Runnable onPlayerThread = () -> {
            try {
                arrival.run();
            } catch (RuntimeException arrivalFailure) {
                log.error("arrival effects for " + who.name() + " failed after the hop landed", arrivalFailure);
            } finally {
                landed.run();
            }
        };
        try {
            scheduler.onEntity(who, onPlayerThread, landed);
        } catch (RuntimeException refused) {
            log.error("arrival of " + who.name() + " could not reach their thread after the hop landed", refused);
            landed.run();
        }
    }
}
