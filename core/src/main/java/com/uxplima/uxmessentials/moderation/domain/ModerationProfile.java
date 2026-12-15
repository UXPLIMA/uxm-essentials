package com.uxplima.uxmessentials.moderation.domain;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record ModerationProfile(PlayerRef target, MuteState mute, JailState jail, TempbanState tempban) {

    public ModerationProfile {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(mute, "mute");
        Objects.requireNonNull(jail, "jail");
        Objects.requireNonNull(tempban, "tempban");
    }

    public static ModerationProfile clean(PlayerRef target) {
        return new ModerationProfile(target, MuteState.none(), JailState.none(), TempbanState.none());
    }

    public boolean isMutedAt(Instant now) {
        return mute.isActiveAt(now);
    }

    public boolean isJailedAt(Instant now) {
        return jail.isActiveAt(now);
    }

    public boolean isTempbannedAt(Instant now) {
        return tempban.isActiveAt(now);
    }

    public ModerationProfile withMute(MuteState replacement) {
        return new ModerationProfile(target, Objects.requireNonNull(replacement, "replacement"), jail, tempban);
    }

    public ModerationProfile withJail(JailState replacement) {
        return new ModerationProfile(target, mute, Objects.requireNonNull(replacement, "replacement"), tempban);
    }

    public ModerationProfile withTempban(TempbanState replacement) {
        return new ModerationProfile(target, mute, jail, Objects.requireNonNull(replacement, "replacement"));
    }
}
