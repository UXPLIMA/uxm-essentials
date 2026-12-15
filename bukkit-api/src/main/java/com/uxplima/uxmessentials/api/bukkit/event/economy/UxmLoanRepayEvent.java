package com.uxplima.uxmessentials.api.bukkit.event.economy;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.view.UxmMoney;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmLoanRepayEvent extends UxmEconomyEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String loanId;
    private final UxmMoney paid;
    private final UxmMoney remaining;

    public UxmLoanRepayEvent(UUID debtorId, String debtorName, String loanId, UxmMoney paid, UxmMoney remaining) {
        super(debtorId, debtorName);
        this.loanId = Objects.requireNonNull(loanId, "loanId");
        this.paid = Objects.requireNonNull(paid, "paid");
        this.remaining = Objects.requireNonNull(remaining, "remaining");
    }

    public String getLoanId() {
        return loanId;
    }

    public UxmMoney getPaid() {
        return paid;
    }

    public UxmMoney getRemaining() {
        return remaining;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
