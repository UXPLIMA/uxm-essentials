package com.uxplima.uxmessentials.api.bukkit.event.trade;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmTradeCancelEvent extends UxmEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID tradeId;
    private final UUID initiatorId;
    private final String initiatorName;
    private final UUID partnerId;
    private final String partnerName;

    public UxmTradeCancelEvent(
            UUID tradeId, UUID initiatorId, String initiatorName, UUID partnerId, String partnerName) {
        this.tradeId = Objects.requireNonNull(tradeId, "tradeId");
        this.initiatorId = Objects.requireNonNull(initiatorId, "initiatorId");
        this.initiatorName = Objects.requireNonNull(initiatorName, "initiatorName");
        this.partnerId = Objects.requireNonNull(partnerId, "partnerId");
        this.partnerName = Objects.requireNonNull(partnerName, "partnerName");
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

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
