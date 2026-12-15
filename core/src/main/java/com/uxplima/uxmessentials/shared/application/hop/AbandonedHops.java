package com.uxplima.uxmessentials.shared.application.hop;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.hop.port.PendingHop;
import com.uxplima.uxmessentials.shared.application.hop.port.PendingHopStore;
import com.uxplima.uxmessentials.shared.application.port.Logger;

final class AbandonedHops {

    private final PendingHopStore store;
    private final Logger log;
    private final Duration expiry;
    private final Clock clock;

    AbandonedHops(PendingHopStore store, Logger log, Duration requestTtl, Clock clock) {
        this.store = Objects.requireNonNull(store, "store");
        this.log = Objects.requireNonNull(log, "log");
        this.expiry = Objects.requireNonNull(requestTtl, "requestTtl").multipliedBy(2);
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    boolean expired(PendingHop hop) {
        return hop.requestedAt().plus(expiry).isBefore(clock.instant());
    }

    boolean claimUnresolvable(PendingHop hop) {
        if (!expired(hop) || store.clear(hop) != 1) {
            return false;
        }
        log.warn(
                "event=cross_server_hop_abandoned player={} kind={} target={} target_server={} origin_server={}"
                        + " amount={} currency={} outcome=claimed_without_refund",
                hop.player(),
                hop.kind(),
                hop.target(),
                hop.targetServer(),
                hop.originServer(),
                hop.charge().map(HopCharge::amount).map(Object::toString).orElse("none"),
                hop.charge().map(HopCharge::currencyId).orElse("none"));
        return true;
    }
}
