package com.uxplima.uxmessentials.economy.application.port;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ItemPurse {

    Optional<Change> give(PlayerRef owner, Money amount);

    Optional<Change> setTo(PlayerRef owner, Money target);

    record Change(BigDecimal before, BigDecimal after) {

        public Change {
            Objects.requireNonNull(before, "before");
            Objects.requireNonNull(after, "after");
        }
    }
}
