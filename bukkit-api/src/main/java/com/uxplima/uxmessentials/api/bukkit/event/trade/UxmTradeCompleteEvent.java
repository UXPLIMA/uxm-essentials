package com.uxplima.uxmessentials.api.bukkit.event.trade;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmEvent;
import com.uxplima.uxmessentials.api.view.UxmMoney;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmTradeCompleteEvent extends UxmEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID tradeId;
    private final UUID initiatorId;
    private final String initiatorName;
    private final UUID partnerId;
    private final String partnerName;
    private final int initiatorItems;
    private final int partnerItems;
    private final List<UxmMoney> initiatorMoney;
    private final List<UxmMoney> partnerMoney;
    private final long initiatorExperience;
    private final long partnerExperience;

    public UxmTradeCompleteEvent(
            UUID tradeId,
            UUID initiatorId,
            String initiatorName,
            UUID partnerId,
            String partnerName,
            int initiatorItems,
            int partnerItems,
            List<UxmMoney> initiatorMoney,
            List<UxmMoney> partnerMoney,
            long initiatorExperience,
            long partnerExperience) {
        this.tradeId = Objects.requireNonNull(tradeId, "tradeId");
        this.initiatorId = Objects.requireNonNull(initiatorId, "initiatorId");
        this.initiatorName = Objects.requireNonNull(initiatorName, "initiatorName");
        this.partnerId = Objects.requireNonNull(partnerId, "partnerId");
        this.partnerName = Objects.requireNonNull(partnerName, "partnerName");
        this.initiatorItems = initiatorItems;
        this.partnerItems = partnerItems;
        this.initiatorMoney = List.copyOf(initiatorMoney);
        this.partnerMoney = List.copyOf(partnerMoney);
        this.initiatorExperience = initiatorExperience;
        this.partnerExperience = partnerExperience;
    }

    public UUID getTradeId() {
        return tradeId;
    }

    public UUID getInitiatorId() {
        return initiatorId;
    }

    public String getInitiatorName() {
        return initiatorName;
    }

    public UUID getPartnerId() {
        return partnerId;
    }

    public String getPartnerName() {
        return partnerName;
    }

    public int getInitiatorItems() {
        return initiatorItems;
    }

    public int getPartnerItems() {
        return partnerItems;
    }

    public List<UxmMoney> getInitiatorMoney() {
        return initiatorMoney;
    }

    public List<UxmMoney> getPartnerMoney() {
        return partnerMoney;
    }

    public long getInitiatorExperience() {
        return initiatorExperience;
    }

    public long getPartnerExperience() {
        return partnerExperience;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
