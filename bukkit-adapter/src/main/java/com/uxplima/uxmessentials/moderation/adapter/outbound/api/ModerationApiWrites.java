package com.uxplima.uxmessentials.moderation.adapter.outbound.api;

import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.Ban;
import com.uxplima.uxmessentials.moderation.application.IssueWarn;
import com.uxplima.uxmessentials.moderation.application.Jail;
import com.uxplima.uxmessentials.moderation.application.Kick;
import com.uxplima.uxmessentials.moderation.application.Mute;
import com.uxplima.uxmessentials.moderation.application.StorageLane;
import com.uxplima.uxmessentials.moderation.application.TempBan;
import com.uxplima.uxmessentials.moderation.application.Unban;
import com.uxplima.uxmessentials.moderation.application.Unjail;
import com.uxplima.uxmessentials.moderation.application.Unmute;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record ModerationApiWrites(
        Ban ban,
        TempBan tempBan,
        Unban unban,
        Mute mute,
        Unmute unmute,
        Kick kick,
        IssueWarn warn,
        Jail jail,
        Unjail unjail,
        StorageLane lane) {

    public ModerationApiWrites {
        Objects.requireNonNull(ban, "ban");
        Objects.requireNonNull(tempBan, "tempBan");
        Objects.requireNonNull(unban, "unban");
        Objects.requireNonNull(mute, "mute");
        Objects.requireNonNull(unmute, "unmute");
        Objects.requireNonNull(kick, "kick");
        Objects.requireNonNull(warn, "warn");
        Objects.requireNonNull(jail, "jail");
        Objects.requireNonNull(unjail, "unjail");
        Objects.requireNonNull(lane, "lane");
    }
}
