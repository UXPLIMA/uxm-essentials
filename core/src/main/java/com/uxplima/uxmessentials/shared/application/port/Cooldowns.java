package com.uxplima.uxmessentials.shared.application.port;

import java.time.Duration;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.permission.SharedPermissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import org.jspecify.annotations.Nullable;

public interface Cooldowns {

    Result<Unit, Duration> check(PlayerRef who, CooldownKind kind);

    void stamp(PlayerRef who, CooldownKind kind);

    Result<Unit, Duration> checkLabel(PlayerRef who, String label);

    void stampLabel(PlayerRef who, String label);

    default void stampLabel(PlayerRef who, String label, Duration configDefault) {
        stampLabel(who, label);
    }

    enum CooldownStartPhase {
        REQUEST,
        ACCEPT,
        TELEPORT
    }

    enum TierRule {
        SET,
        CAP
    }

    record CooldownKind(
            String feature, String stampScope, long defaultSeconds, CooldownStartPhase startPhase, TierRule tierRule) {

        public CooldownKind {
            if (feature == null || feature.isBlank()) {
                throw new IllegalArgumentException("feature must be non-blank");
            }
            if (stampScope == null || stampScope.isBlank()) {
                throw new IllegalArgumentException("stampScope must be non-blank");
            }
            if (defaultSeconds < 0) {
                throw new IllegalArgumentException("defaultSeconds must be >= 0: " + defaultSeconds);
            }
            Objects.requireNonNull(startPhase, "startPhase");
            Objects.requireNonNull(tierRule, "tierRule");
        }

        public CooldownKind(String feature, long defaultSeconds, CooldownStartPhase startPhase) {
            this(feature, feature, defaultSeconds, startPhase, TierRule.SET);
        }

        public static CooldownKind onTeleport(String feature, long defaultSeconds) {
            return new CooldownKind(feature, defaultSeconds, CooldownStartPhase.TELEPORT);
        }

        public static CooldownKind scoped(
                String feature, String stampScope, long defaultSeconds, CooldownStartPhase startPhase) {
            return new CooldownKind(feature, stampScope, defaultSeconds, startPhase, TierRule.CAP);
        }

        public String cooldownNode() {
            return SharedPermissions.featureCooldown(feature);
        }

        public String bypassNode() {
            return SharedPermissions.featureCooldownBypass(feature);
        }

        public Duration defaultDuration() {
            return Duration.ofSeconds(defaultSeconds);
        }

        public CooldownKind withStartPhase(@Nullable CooldownStartPhase phase) {
            return new CooldownKind(feature, stampScope, defaultSeconds, phase == null ? startPhase : phase, tierRule);
        }
    }
}
