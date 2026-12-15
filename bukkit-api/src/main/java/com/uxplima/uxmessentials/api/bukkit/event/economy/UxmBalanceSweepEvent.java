package com.uxplima.uxmessentials.api.bukkit.event.economy;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmEvent;
import com.uxplima.uxmessentials.api.view.UxmMoney;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmBalanceSweepEvent extends UxmEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    public enum Kind {
        GIVE_ALL,
        RESET_ALL
    }

    public enum Scope {
        PLAYERS,
        ALL_ACCOUNTS
    }

    private final Kind kind;
    private final Scope scope;
    private final UxmMoney amount;
    private final int accounts;
    private final int skipped;
    private final UUID actorId;
    private final String actorName;
    private final Instant occurredAt;

    public UxmBalanceSweepEvent(
            Kind kind,
            Scope scope,
            UxmMoney amount,
            int accounts,
            int skipped,
            UUID actorId,
            String actorName,
            Instant occurredAt) {
        this.kind = Objects.requireNonNull(kind, "kind");
        this.scope = Objects.requireNonNull(scope, "scope");
        this.amount = Objects.requireNonNull(amount, "amount");
        this.accounts = accounts;
        this.skipped = skipped;
        this.actorId = Objects.requireNonNull(actorId, "actorId");
        this.actorName = Objects.requireNonNull(actorName, "actorName");
        this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
    }

    public Kind getKind() {
        return kind;
    }

    public Scope getScope() {
        return scope;
    }

    public UxmMoney getAmount() {
        return amount;
    }

    public int getAccounts() {
        return accounts;
    }

    public int getSkipped() {
        return skipped;
    }

    public UUID getActorId() {
        return actorId;
    }

    public String getActorName() {
        return actorName;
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
