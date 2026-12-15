package com.uxplima.uxmessentials.api.bukkit.event.moderation;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.view.UxmIssuer;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmPlayerWarnEvent extends UxmModerationEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UxmIssuer issuer;
    private final Optional<String> reason;
    private final Optional<Instant> expiresAt;
    private final int totalWarnings;

    public UxmPlayerWarnEvent(
            UUID targetId,
            String targetName,
            UxmIssuer issuer,
            Optional<String> reason,
            Optional<Instant> expiresAt,
            int totalWarnings,
            Instant at) {
        super(targetId, targetName, at);
        this.issuer = Objects.requireNonNull(issuer, "issuer");
        this.reason = Objects.requireNonNull(reason, "reason");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        this.totalWarnings = totalWarnings;
    }

    public UxmIssuer getIssuer() {
        return issuer;
    }

    public Optional<String> getReason() {
        return reason;
    }

    public Optional<Instant> getExpiresAt() {
        return expiresAt;
    }

    public int getTotalWarnings() {
        return totalWarnings;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
