package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

import org.jspecify.annotations.NullMarked;

@NullMarked
public interface BusHealth {

    boolean enabled();

    String transport();

    Optional<ProxyLink> proxy();

    Optional<Boolean> redisConnected();

    Duration answerWindow();

    record ProxyLink(
            boolean signing,
            boolean registered,
            OptionalLong lastAnswerMillis,
            boolean waitingForPlayer,
            long refusedFrames,
            OptionalLong lastRefusedMillis) {

        public ProxyLink {
            Objects.requireNonNull(lastAnswerMillis, "lastAnswerMillis");
            Objects.requireNonNull(lastRefusedMillis, "lastRefusedMillis");
        }

        public boolean answeredWithin(long now, Duration window) {
            return registered
                    && lastAnswerMillis.isPresent()
                    && now - lastAnswerMillis.getAsLong() <= window.toMillis();
        }

        public boolean refusedWithin(long now, Duration window) {
            return lastRefusedMillis.isPresent() && now - lastRefusedMillis.getAsLong() <= window.toMillis();
        }
    }
}
