package com.uxplima.uxmessentials.security.adapter.outbound;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.application.TempBan;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.security.application.port.LockoutBan;
import com.uxplima.uxmessentials.shared.adapter.outbound.hud.HudText;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ModerationLockoutBan implements LockoutBan {

    private final TempBan tempBan;
    private final PlayerRef issuer;

    public ModerationLockoutBan(TempBan tempBan, PlayerRef issuer) {
        this.tempBan = Objects.requireNonNull(tempBan, "tempBan");
        this.issuer = Objects.requireNonNull(issuer, "issuer");
    }

    @Override
    public boolean ban(PlayerRef target, Duration duration, String reason) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(duration, "duration");
        Objects.requireNonNull(reason, "reason");
        if (duration.isZero() || duration.isNegative()) {
            return false;
        }
        String recorded = HudText.lineFor(target.uuid(), reason);
        return tempBan.tempban(
                        issuer,
                        target,
                        SanctionDuration.format(duration),
                        recorded.isBlank() ? Optional.empty() : Optional.of(recorded),
                        false)
                .isOk();
    }
}
