package com.uxplima.uxmessentials.poses.application;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.port.Cooldowns;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns.CooldownKind;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns.CooldownStartPhase;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.Nullable;

public final class PoseCooldown {

    private static final CooldownKind KIND = new CooldownKind("poses", 0L, CooldownStartPhase.TELEPORT);

    private final @Nullable Cooldowns cooldowns;

    private PoseCooldown(@Nullable Cooldowns cooldowns) {
        this.cooldowns = cooldowns;
    }

    public static PoseCooldown backedBy(Cooldowns cooldowns) {
        return new PoseCooldown(Objects.requireNonNull(cooldowns, "cooldowns"));
    }

    public static PoseCooldown unlimited() {
        return new PoseCooldown(null);
    }

    public Optional<Duration> remaining(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        if (cooldowns == null) {
            return Optional.empty();
        }
        return cooldowns.check(who, KIND).asError();
    }

    public void stamp(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        if (cooldowns != null) {
            cooldowns.stamp(who, KIND);
        }
    }
}
