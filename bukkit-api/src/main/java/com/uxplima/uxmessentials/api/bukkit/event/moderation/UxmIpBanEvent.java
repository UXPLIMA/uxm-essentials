package com.uxplima.uxmessentials.api.bukkit.event.moderation;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmEvent;
import com.uxplima.uxmessentials.api.view.UxmIssuer;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmIpBanEvent extends UxmEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String ip;
    private final Optional<UUID> target;
    private final Optional<Instant> until;
    private final Optional<String> reason;
    private final UxmIssuer issuer;
    private final Instant issuedAt;

    public UxmIpBanEvent(
            String ip,
            Optional<UUID> target,
            Optional<Instant> until,
            Optional<String> reason,
            UxmIssuer issuer,
            Instant issuedAt) {
        this.ip = Objects.requireNonNull(ip, "ip");
        this.target = Objects.requireNonNull(target, "target");
        this.until = Objects.requireNonNull(until, "until");
        this.reason = Objects.requireNonNull(reason, "reason");
        this.issuer = Objects.requireNonNull(issuer, "issuer");
        this.issuedAt = Objects.requireNonNull(issuedAt, "issuedAt");
    }

    public String getIp() {
        return ip;
    }

    public Optional<UUID> getTarget() {
        return target;
    }

    public Optional<Instant> getUntil() {
        return until;
    }

    public Optional<String> getReason() {
        return reason;
    }

    public UxmIssuer getIssuer() {
        return issuer;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
