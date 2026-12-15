package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.messaging.application.port.MuteAnswer;
import com.uxplima.uxmessentials.messaging.application.port.MutePolicy;
import com.uxplima.uxmessentials.moderation.application.Ban;
import com.uxplima.uxmessentials.moderation.application.SanctionReasons;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.DrawnReason;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.JailState;
import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.moderation.domain.TempbanState;
import com.uxplima.uxmessentials.shared.application.port.Messages;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.application.port.JailGate;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class GateModerationPlaceholders implements ModerationPlaceholders {

    private final MutePolicy mutePolicy;
    private final JailGate jailGate;
    private final ModerationRepository repository;
    private final Sanctions sanctions;
    private final Messages messages;
    private final Clock clock;

    public GateModerationPlaceholders(
            MutePolicy mutePolicy,
            JailGate jailGate,
            ModerationRepository repository,
            Sanctions sanctions,
            Messages messages,
            Clock clock) {
        this.mutePolicy = Objects.requireNonNull(mutePolicy, "mutePolicy");
        this.jailGate = Objects.requireNonNull(jailGate, "jailGate");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.sanctions = Objects.requireNonNull(sanctions, "sanctions");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public MuteAnswer muted(PlayerRef who) {
        return mutePolicy.check(Objects.requireNonNull(who, "who"));
    }

    @Override
    public boolean isJailed(PlayerRef who) {
        return jailGate.isJailed(Objects.requireNonNull(who, "who"));
    }

    @Override
    public boolean isFrozen(PlayerRef who) {
        return sanctions.isFrozen(Objects.requireNonNull(who, "who"));
    }

    @Override
    public int warnCount(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return repository.warns(who, clock.instant()).size();
    }

    @Override
    public Optional<SanctionView> activeBan(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Instant now = clock.instant();
        if (repository.loadTempban(who) instanceof TempbanState.Active ban && ban.isActiveAt(now)) {
            Optional<Duration> remaining = Ban.endOf(ban).map(end -> positive(Duration.between(now, end)));
            return Optional.of(view(remaining, reason(who, ban.reason(), ban.drawnReason()), ban.issuer()));
        }
        return Optional.empty();
    }

    @Override
    public Optional<SanctionView> activeMute(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Instant now = clock.instant();
        MuteState mute = repository.loadMute(who);
        if (!mute.isActiveAt(now)) {
            return Optional.empty();
        }
        if (mute instanceof MuteState.Timed timed) {
            return Optional.of(view(
                    Optional.of(positive(Duration.between(now, timed.until()))),
                    reason(who, timed.reason(), timed.drawnReason()),
                    timed.issuer()));
        }
        if (mute instanceof MuteState.Permanent permanent) {
            return Optional.of(view(
                    Optional.empty(), reason(who, permanent.reason(), permanent.drawnReason()), permanent.issuer()));
        }
        return Optional.empty();
    }

    @Override
    public Optional<JailView> activeJail(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        Instant now = clock.instant();
        if (repository.loadJail(who) instanceof JailState.Active jail && jail.isActiveAt(now)) {
            return Optional.of(new JailView(
                    jail.jail(),
                    jailRemaining(now, jail),
                    jail.isOnlineTimed(),
                    jail.reason().orElse(PlaceholderResolver.EMPTY),
                    jail.issuer().name()));
        }
        return Optional.empty();
    }

    private static Optional<Duration> jailRemaining(Instant now, JailState.Active jail) {
        if (jail.remaining().isPresent()) {
            return Optional.of(positive(jail.remaining().get()));
        }
        return jail.until().map(until -> positive(Duration.between(now, until)));
    }

    private Optional<String> reason(PlayerRef who, Optional<String> text, Optional<DrawnReason> drawn) {
        return SanctionReasons.read(messages, who, text, drawn);
    }

    private static SanctionView view(Optional<Duration> remaining, Optional<String> reason, Issuer issuer) {
        return new SanctionView(remaining, reason.orElse(PlaceholderResolver.EMPTY), issuer.name());
    }

    private static Duration positive(Duration duration) {
        return duration.isNegative() ? Duration.ZERO : duration;
    }
}
