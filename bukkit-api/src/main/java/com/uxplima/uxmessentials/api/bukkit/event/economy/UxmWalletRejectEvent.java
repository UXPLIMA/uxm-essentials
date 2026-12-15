package com.uxplima.uxmessentials.api.bukkit.event.economy;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.view.UxmEconomyRejection;
import com.uxplima.uxmessentials.api.view.UxmMoney;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmWalletRejectEvent extends UxmEconomyEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UxmMoney requested;
    private final UxmMoney available;
    private final UxmEconomyRejection reason;
    private final Instant occurredAt;

    public UxmWalletRejectEvent(
            UUID ownerId,
            String ownerName,
            UxmMoney requested,
            UxmMoney available,
            UxmEconomyRejection reason,
            Instant occurredAt) {
        super(ownerId, ownerName);
        this.requested = Objects.requireNonNull(requested, "requested");
        this.available = Objects.requireNonNull(available, "available");
        this.reason = Objects.requireNonNull(reason, "reason");
        this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
    }

    public UxmMoney getRequested() {
        return requested;
    }

    public UxmMoney getAvailable() {
        return available;
    }

    public UxmEconomyRejection getReason() {
        return reason;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
