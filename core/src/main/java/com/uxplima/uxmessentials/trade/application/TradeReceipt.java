package com.uxplima.uxmessentials.trade.application;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.domain.OfferedItem;
import com.uxplima.uxmessentials.trade.domain.TradeOffer;
import com.uxplima.uxmessentials.trade.domain.TradeSession;
import com.uxplima.uxmessentials.trade.domain.TradeSide;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record TradeReceipt(
        PlayerRef initiator,
        PlayerRef partner,
        int initiatorItems,
        int partnerItems,
        Map<String, BigDecimal> initiatorMoney,
        Map<String, BigDecimal> partnerMoney,
        long initiatorExperience,
        long partnerExperience) {

    public TradeReceipt {
        Objects.requireNonNull(initiator, "initiator");
        Objects.requireNonNull(partner, "partner");
        Objects.requireNonNull(initiatorMoney, "initiatorMoney");
        Objects.requireNonNull(partnerMoney, "partnerMoney");
        initiatorMoney = Map.copyOf(initiatorMoney);
        partnerMoney = Map.copyOf(partnerMoney);
        if (initiatorItems < 0 || partnerItems < 0) {
            throw new IllegalArgumentException("item counts must not be negative");
        }
        if (initiatorExperience < 0 || partnerExperience < 0) {
            throw new IllegalArgumentException("experience must not be negative");
        }
    }

    public static TradeReceipt of(TradeSession session) {
        Objects.requireNonNull(session, "session");
        TradeOffer initiatorOffer = session.offer(TradeSide.INITIATOR);
        TradeOffer partnerOffer = session.offer(TradeSide.PARTNER);
        return new TradeReceipt(
                session.participant(TradeSide.INITIATOR),
                session.participant(TradeSide.PARTNER),
                totalItems(initiatorOffer),
                totalItems(partnerOffer),
                initiatorOffer.money(),
                partnerOffer.money(),
                initiatorOffer.experience(),
                partnerOffer.experience());
    }

    private static int totalItems(TradeOffer offer) {
        int total = 0;
        for (OfferedItem item : offer.items()) {
            total += item.amount();
        }
        return total;
    }
}
