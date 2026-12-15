package com.uxplima.uxmessentials.economy.application.port;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.economy.domain.EconomyReason;

public interface ItemDeliveryQueue {

    List<ItemDelivery> claimable(UUID owner, boolean withHeldBack);

    List<UUID> waiting(List<UUID> owners);

    Set<String> resetsWaiting(UUID owner);

    void queueGive(String sweepId, List<UUID> owners, String currency, BigDecimal amount, EconomyReason reason);

    Optional<ItemDelivery> claim(String id, String claimant);

    boolean touch(String id, String claimant);

    boolean finish(String id, String claimant, BigDecimal rest);

    void release(String id, String claimant);

    enum Kind {
        GIVE,
        RESET
    }

    record ItemDelivery(String id, UUID owner, String currency, Kind kind, BigDecimal amount, EconomyReason reason) {

        public ItemDelivery {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(owner, "owner");
            Objects.requireNonNull(currency, "currency");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(amount, "amount");
            Objects.requireNonNull(reason, "reason");
        }
    }
}
