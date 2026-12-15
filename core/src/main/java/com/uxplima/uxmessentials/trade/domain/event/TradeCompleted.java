package com.uxplima.uxmessentials.trade.domain.event;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.domain.TradeId;

public record TradeCompleted(
        TradeId id,
        PlayerRef initiator,
        PlayerRef partner,
        int initiatorItems,
        int partnerItems,
        Map<String, BigDecimal> initiatorMoney,
        Map<String, BigDecimal> partnerMoney,
        long initiatorExperience,
        long partnerExperience)
        implements TradeEvent {

    public TradeCompleted {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(initiator, "initiator");
        Objects.requireNonNull(partner, "partner");
        initiatorMoney = Map.copyOf(initiatorMoney);
        partnerMoney = Map.copyOf(partnerMoney);
        if (initiatorItems < 0 || partnerItems < 0) {
            throw new IllegalArgumentException("item counts must not be negative");
        }
        if (initiatorExperience < 0 || partnerExperience < 0) {
            throw new IllegalArgumentException("experience must not be negative");
        }
    }
}
