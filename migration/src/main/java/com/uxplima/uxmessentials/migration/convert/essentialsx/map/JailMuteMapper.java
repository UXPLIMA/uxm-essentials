package com.uxplima.uxmessentials.migration.convert.essentialsx.map;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.migration.convert.essentialsx.parse.EssXJail;
import com.uxplima.uxmessentials.migration.convert.essentialsx.parse.EssXModeration;
import com.uxplima.uxmessentials.migration.convert.essentialsx.parse.EssXMute;
import com.uxplima.uxmessentials.migration.convert.map.ImportedModeration;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.JailState;
import com.uxplima.uxmessentials.moderation.domain.ModerationProfile;
import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class JailMuteMapper {

    private static final String SOURCE_ISSUER = "EssentialsX";

    public Optional<ImportedModeration> map(PlayerRef owner, EssXModeration src) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(src, "src");
        if (src.isEmpty()) {
            return Optional.empty();
        }
        ModerationProfile profile = ModerationProfile.clean(owner)
                .withMute(src.mute().map(this::toMute).orElseGet(MuteState::none))
                .withJail(src.jail().map(this::toJail).orElseGet(JailState::none));
        return Optional.of(new ImportedModeration(
                profile, src.mute().isPresent(), src.jail().isPresent()));
    }

    private MuteState toMute(EssXMute src) {
        Issuer issuer = Issuer.console(SOURCE_ISSUER);
        return src.expiryEpochMillis()
                .map(Instant::ofEpochMilli)
                .map(until -> MuteState.timed(until, issuer, src.reason(), Instant.EPOCH))
                .orElseGet(() -> MuteState.permanent(issuer, src.reason(), Instant.EPOCH));
    }

    private JailState toJail(EssXJail src) {
        Issuer issuer = Issuer.console(SOURCE_ISSUER);
        Optional<Long> wallClock = src.wallClockExpiryEpochMillis();
        if (wallClock.isPresent()) {
            Instant until = Instant.ofEpochMilli(wallClock.get());
            return JailState.wallClockTimed(src.jailName(), until, issuer, Optional.empty(), Instant.EPOCH);
        }
        Optional<Long> online = src.onlineMillisRemaining();
        if (online.isPresent()) {
            Duration remaining = Duration.ofMillis(online.get());
            return JailState.onlineTimed(src.jailName(), remaining, issuer, Optional.empty(), Instant.EPOCH);
        }
        return JailState.permanent(src.jailName(), issuer, Optional.empty(), Instant.EPOCH);
    }
}
