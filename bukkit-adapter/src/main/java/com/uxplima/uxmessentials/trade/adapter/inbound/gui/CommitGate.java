package com.uxplima.uxmessentials.trade.adapter.inbound.gui;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import com.uxplima.uxmessentials.trade.domain.TradeSide;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class CommitGate {

    enum Decision {
        WAIT,
        SETTLE,
        RETURN
    }

    private static final int IDLE = 0;
    private static final int FREEZING = 1;
    private static final int ABORTING = 2;
    private static final int SETTLING = 3;
    private static final int RETURNED = 4;

    private final AtomicInteger hopsLeft;
    private final AtomicInteger state = new AtomicInteger(IDLE);
    private final AtomicBoolean initiatorFrozen = new AtomicBoolean();
    private final AtomicBoolean partnerFrozen = new AtomicBoolean();

    CommitGate(int hops) {
        if (hops <= 0) {
            throw new IllegalArgumentException("hops must be positive: " + hops);
        }
        this.hopsLeft = new AtomicInteger(hops);
    }

    void arm() {
        state.compareAndSet(IDLE, FREEZING);
    }

    boolean claimSide(TradeSide side) {
        int now = state.get();
        if (now != FREEZING && now != ABORTING) {
            return false;
        }
        AtomicBoolean frozen = side == TradeSide.INITIATOR ? initiatorFrozen : partnerFrozen;
        return frozen.compareAndSet(false, true);
    }

    Decision frozen() {
        return hopDone();
    }

    Decision retired() {
        state.compareAndSet(FREEZING, ABORTING);
        return hopDone();
    }

    boolean takeOverForStop() {
        return state.compareAndSet(FREEZING, RETURNED) || state.compareAndSet(ABORTING, RETURNED);
    }

    private Decision hopDone() {
        if (hopsLeft.decrementAndGet() != 0) {
            return Decision.WAIT;
        }
        if (state.compareAndSet(FREEZING, SETTLING)) {
            return Decision.SETTLE;
        }
        if (state.compareAndSet(ABORTING, RETURNED)) {
            return Decision.RETURN;
        }
        return Decision.WAIT;
    }
}
