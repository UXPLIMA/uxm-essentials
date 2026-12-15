package com.uxplima.uxmessentials.moderation.adapter.inbound.gui;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.application.Ban;
import com.uxplima.uxmessentials.moderation.application.SanctionReasons;
import com.uxplima.uxmessentials.moderation.domain.BanEntry;
import com.uxplima.uxmessentials.moderation.domain.DrawnReason;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.JailEntry;
import com.uxplima.uxmessentials.moderation.domain.MuteEntry;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ActivePunishment(
        PunishmentKind kind,
        UUID target,
        String targetName,
        Issuer issuer,
        Optional<String> reason,
        Optional<Instant> until,
        Optional<Duration> remaining,
        Optional<DrawnReason> drawnReason) {

    public ActivePunishment {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(targetName, "targetName");
        Objects.requireNonNull(issuer, "issuer");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(until, "until");
        Objects.requireNonNull(remaining, "remaining");
        Objects.requireNonNull(drawnReason, "drawnReason");
    }

    public ActivePunishment readBy(Messages messages, PlayerRef viewer) {
        if (drawnReason.isEmpty()) {
            return this;
        }
        return new ActivePunishment(
                kind,
                target,
                targetName,
                issuer,
                SanctionReasons.read(messages, viewer, reason, drawnReason),
                until,
                remaining,
                Optional.empty());
    }

    public static ActivePunishment ofBan(BanEntry ban, String targetName) {
        Objects.requireNonNull(ban, "ban");
        return new ActivePunishment(
                PunishmentKind.BAN,
                ban.target(),
                targetName,
                ban.issuer(),
                ban.reason(),
                Ban.endOf(ban),
                Optional.empty(),
                ban.drawnReason());
    }

    public static ActivePunishment ofMute(MuteEntry mute, String targetName) {
        Objects.requireNonNull(mute, "mute");
        return new ActivePunishment(
                PunishmentKind.MUTE,
                mute.target(),
                targetName,
                mute.issuer(),
                mute.reason(),
                mute.until(),
                Optional.empty(),
                mute.drawnReason());
    }

    public static ActivePunishment ofJail(JailEntry jail, String targetName) {
        Objects.requireNonNull(jail, "jail");
        return new ActivePunishment(
                PunishmentKind.JAIL,
                jail.target(),
                targetName,
                jail.issuer(),
                jail.reason(),
                jail.until(),
                jail.remaining(),
                Optional.empty());
    }

    public boolean isPermanent() {
        return until.isEmpty() && remaining.isEmpty();
    }
}
