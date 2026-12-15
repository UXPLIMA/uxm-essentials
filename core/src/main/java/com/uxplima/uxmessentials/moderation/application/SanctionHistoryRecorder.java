package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.application.port.SanctionHistory;
import com.uxplima.uxmessentials.moderation.domain.DrawnReason;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.SanctionAction;
import com.uxplima.uxmessentials.moderation.domain.SanctionHistoryEntry;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class SanctionHistoryRecorder {

    private static final UUID NO_UUID = new UUID(0L, 0L);

    private final SanctionHistory store;
    private final Clock clock;

    public SanctionHistoryRecorder(SanctionHistory store, Clock clock) {
        this.store = Objects.requireNonNull(store, "store");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void ban(PlayerRef actor, PlayerRef target, Optional<String> reason, Optional<Instant> expiry) {
        ban(actor, target, reason, expiry, clock.instant());
    }

    public void ban(PlayerRef actor, PlayerRef target, Optional<String> reason, Optional<Instant> expiry, Instant at) {
        ban(actor, target, reason, Optional.empty(), expiry, at);
    }

    public void ban(
            PlayerRef actor,
            PlayerRef target,
            Optional<String> reason,
            Optional<DrawnReason> drawn,
            Optional<Instant> expiry,
            Instant at) {
        Objects.requireNonNull(target, "target");
        append(SanctionAction.BAN, target.uuid(), actor, reason, drawn, expiry, Optional.empty(), at);
    }

    public void banIp(
            PlayerRef actor, Optional<UUID> target, String ip, Optional<String> reason, Optional<Instant> expiry) {
        banIp(actor, target, ip, reason, expiry, clock.instant());
    }

    public void banIp(
            PlayerRef actor,
            Optional<UUID> target,
            String ip,
            Optional<String> reason,
            Optional<Instant> expiry,
            Instant at) {
        banIp(actor, target, ip, reason, Optional.empty(), expiry, at);
    }

    public void banIp(
            PlayerRef actor,
            Optional<UUID> target,
            String ip,
            Optional<String> reason,
            Optional<DrawnReason> drawn,
            Optional<Instant> expiry,
            Instant at) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(ip, "ip");
        append(SanctionAction.BAN, target.orElse(NO_UUID), actor, reason, drawn, expiry, Optional.of(ip), at);
    }

    public void unban(PlayerRef actor, PlayerRef target) {
        Objects.requireNonNull(target, "target");
        append(SanctionAction.UNBAN, target.uuid(), actor, Optional.empty(), Optional.empty(), Optional.empty());
    }

    public void unbanIp(PlayerRef actor, String ip) {
        Objects.requireNonNull(ip, "ip");
        append(SanctionAction.UNBAN, NO_UUID, actor, Optional.empty(), Optional.empty(), Optional.of(ip));
    }

    public void mute(PlayerRef actor, PlayerRef target, Optional<String> reason, Optional<Instant> expiry) {
        mute(actor, target, reason, Optional.empty(), expiry);
    }

    public void mute(
            PlayerRef actor,
            PlayerRef target,
            Optional<String> reason,
            Optional<DrawnReason> drawn,
            Optional<Instant> expiry) {
        Objects.requireNonNull(target, "target");
        append(SanctionAction.MUTE, target.uuid(), actor, reason, drawn, expiry, Optional.empty(), clock.instant());
    }

    public void inheritedMute(
            Issuer issuer, PlayerRef target, DrawnReason drawn, Optional<String> reason, Optional<Instant> expiry) {
        Objects.requireNonNull(issuer, "issuer");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(drawn, "drawn");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(expiry, "expiry");
        store.append(new SanctionHistoryEntry(
                SanctionAction.MUTE,
                target.uuid(),
                issuer,
                reason,
                clock.instant(),
                expiry,
                Optional.empty(),
                Optional.of(drawn)));
    }

    public void unmute(PlayerRef actor, PlayerRef target) {
        Objects.requireNonNull(target, "target");
        append(SanctionAction.UNMUTE, target.uuid(), actor, Optional.empty(), Optional.empty(), Optional.empty());
    }

    public void warn(PlayerRef actor, PlayerRef target, Optional<String> reason, Optional<Instant> expiry) {
        Objects.requireNonNull(target, "target");
        append(SanctionAction.WARN, target.uuid(), actor, reason, expiry, Optional.empty());
    }

    public void kick(PlayerRef actor, PlayerRef target, Optional<String> reason) {
        kick(actor, target, reason, Optional.empty());
    }

    public void kick(PlayerRef actor, PlayerRef target, Optional<String> reason, Optional<DrawnReason> drawn) {
        Objects.requireNonNull(target, "target");
        append(
                SanctionAction.KICK,
                target.uuid(),
                actor,
                reason,
                drawn,
                Optional.empty(),
                Optional.empty(),
                clock.instant());
    }

    public void kicks(PlayerRef actor, List<PlayerRef> targets, Optional<String> reason) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(targets, "targets");
        Objects.requireNonNull(reason, "reason");
        Instant at = clock.instant();
        Issuer issuer = Issuer.of(actor);
        store.appendAll(targets.stream()
                .map(target -> new SanctionHistoryEntry(
                        SanctionAction.KICK, target.uuid(), issuer, reason, at, Optional.empty(), Optional.empty()))
                .toList());
    }

    private void append(
            SanctionAction action,
            UUID target,
            PlayerRef actor,
            Optional<String> reason,
            Optional<Instant> expiry,
            Optional<String> ip) {
        append(action, target, actor, reason, Optional.empty(), expiry, ip, clock.instant());
    }

    private void append(
            SanctionAction action,
            UUID target,
            PlayerRef actor,
            Optional<String> reason,
            Optional<DrawnReason> drawn,
            Optional<Instant> expiry,
            Optional<String> ip,
            Instant at) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(drawn, "drawn");
        Objects.requireNonNull(expiry, "expiry");
        Objects.requireNonNull(at, "at");
        store.append(new SanctionHistoryEntry(action, target, Issuer.of(actor), reason, at, expiry, ip, drawn));
    }
}
