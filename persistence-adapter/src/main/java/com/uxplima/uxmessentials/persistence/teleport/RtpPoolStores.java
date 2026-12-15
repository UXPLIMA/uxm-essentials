package com.uxplima.uxmessentials.persistence.teleport;

import java.time.Clock;
import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.teleport.application.port.RtpPoolStore;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RtpPoolStores {

    private RtpPoolStores() {}

    public static RtpPoolStore cached(Persistence persistence, int maxPerWorld, Clock clock) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(clock, "clock");
        return new CachedRtpPoolStore(new JooqRtpPoolRepository(persistence.dsl(), maxPerWorld, clock));
    }
}
