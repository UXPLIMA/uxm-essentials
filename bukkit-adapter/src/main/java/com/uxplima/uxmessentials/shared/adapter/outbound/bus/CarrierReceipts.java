package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.LongSupplier;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CarrierReceipts {

    static final int KEPT = 256;

    private final LongSupplier clock;
    private final Map<UUID, Receipt> byFrame = new LinkedHashMap<>(KEPT, 0.75f, false) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, Receipt> eldest) {
            return size() > KEPT;
        }
    };

    public CarrierReceipts(LongSupplier clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void received(UUID frameId, UUID carrier) {
        Objects.requireNonNull(frameId, "frameId");
        Objects.requireNonNull(carrier, "carrier");
        Receipt receipt = new Receipt(carrier, clock.getAsLong());
        synchronized (byFrame) {
            byFrame.put(frameId, receipt);
        }
    }

    public Optional<Receipt> take(UUID frameId) {
        Objects.requireNonNull(frameId, "frameId");
        synchronized (byFrame) {
            return Optional.ofNullable(byFrame.remove(frameId));
        }
    }

    public long now() {
        return clock.getAsLong();
    }

    public record Receipt(UUID carrier, long receivedNanos) {

        public Receipt {
            Objects.requireNonNull(carrier, "carrier");
        }
    }
}
