package com.uxplima.uxmessentials.api.bukkit.event.moderation;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.view.UxmIssuer;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmPlayerTempbanEvent extends UxmModerationEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UxmIssuer issuer;
    private final Optional<String> reason;
    private final Instant until;
    private final boolean permanent;

    public UxmPlayerTempbanEvent(
            UUID targetId, String targetName, UxmIssuer issuer, Optional<String> reason, Instant until, Instant at) {
        this(targetId, targetName, issuer, reason, until, false, at);
    }

    public UxmPlayerTempbanEvent(
            UUID targetId,
            String targetName,
            UxmIssuer issuer,
            Optional<String> reason,
            Instant until,
            boolean permanent,
            Instant at) {
        super(targetId, targetName, at);
        this.issuer = Objects.requireNonNull(issuer, "issuer");
        this.reason = Objects.requireNonNull(reason, "reason");
        this.until = Objects.requireNonNull(until, "until");
        this.permanent = permanent;
    }

    public UxmIssuer getIssuer() {
        return issuer;
    }

    public Optional<String> getReason() {
        return reason;
    }

    public Instant getUntil() {
        return until;
    }

    public boolean isPermanent() {
        return permanent;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
