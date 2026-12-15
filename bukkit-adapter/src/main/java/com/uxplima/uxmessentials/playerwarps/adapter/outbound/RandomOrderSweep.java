package com.uxplima.uxmessentials.playerwarps.adapter.outbound;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpShuffle;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RandomOrderSweep extends AbstractPeriodicSweep {

    private final PlayerWarpShuffle shuffle;
    private final long roundMillis;

    public RandomOrderSweep(PlayerWarpShuffle shuffle, Scheduler scheduler, Duration round, Clock clock, Logger log) {
        super(scheduler, round, clock, log);
        this.shuffle = Objects.requireNonNull(shuffle, "shuffle");
        this.roundMillis = round.toMillis();
    }

    @Override
    protected boolean enabled() {
        return roundMillis > 0;
    }

    @Override
    protected boolean passOnStart() {
        return true;
    }

    @Override
    protected Duration untilNextPass() {
        return Duration.ofMillis(roundMillis - Math.floorMod(clock.millis(), roundMillis));
    }

    @Override
    public void sweepOnce() {
        long round = Math.floorDiv(clock.millis(), roundMillis);
        int moved = shuffle.shuffle(round);
        log.debug("event=playerwarp_random_order round={} moved={}", round, moved);
    }
}
