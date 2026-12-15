package com.uxplima.uxmessentials.moderation.application;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.domain.DrawnReason;
import com.uxplima.uxmessentials.moderation.domain.ModerationError;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.moderation.domain.WarnEscalation;
import com.uxplima.uxmessentials.moderation.domain.WarnEscalation.EscalationStep;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public final class WarnEscalator {

    private static final PlayerRef SYSTEM_ACTOR = PlayerRef.system("system");

    private final WarnEscalation ladder;
    private final Mute mute;
    private final TempBan tempBan;
    private final Ban ban;
    private final Kick kick;
    private final Notifier notifier;

    public WarnEscalator(WarnEscalation ladder, Mute mute, TempBan tempBan, Ban ban, Kick kick, Notifier notifier) {
        this.ladder = Objects.requireNonNull(ladder, "ladder");
        this.mute = Objects.requireNonNull(mute, "mute");
        this.tempBan = Objects.requireNonNull(tempBan, "tempBan");
        this.ban = Objects.requireNonNull(ban, "ban");
        this.kick = Objects.requireNonNull(kick, "kick");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void escalate(
            PlayerRef actor, PlayerRef target, int newWarnCount, Optional<String> warnReason, boolean silent) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(warnReason, "warnReason");
        Optional<EscalationStep> step = ladder.stepFor(newWarnCount);
        if (step.isEmpty()) {
            return;
        }
        EscalationStep rung = step.get();
        Optional<DrawnReason> drawn = Optional.of(DrawnReason.warnStep(newWarnCount, warnReason));
        Optional<String> reason = SanctionReasons.read(notifier::render, target, Optional.empty(), drawn);
        Result<EscalationOutcome, ModerationError> outcome = applyAction(actor, target, rung, reason, drawn, silent);
        notifier.send(
                actor,
                messageFor(outcome),
                Map.of("action", rung.action().name().toLowerCase(Locale.ROOT)));
    }

    private Result<EscalationOutcome, ModerationError> applyAction(
            PlayerRef told,
            PlayerRef target,
            EscalationStep rung,
            Optional<String> reason,
            Optional<DrawnReason> drawn,
            boolean silent) {
        String span = rung.duration().map(SanctionDuration::format).orElse("");
        return switch (rung.action()) {
            case MUTE -> mute.escalate(SYSTEM_ACTOR, told, target, "", reason, drawn, silent);
            case TEMPMUTE -> mute.escalate(SYSTEM_ACTOR, told, target, span, reason, drawn, silent);
            case KICK ->
                kick.kick(SYSTEM_ACTOR, told, target, reason, drawn, silent).map(done -> EscalationOutcome.APPLIED);
            case TEMPBAN -> tempBan.escalate(SYSTEM_ACTOR, told, target, span, reason, drawn, silent);
            case BAN -> ban.escalate(SYSTEM_ACTOR, told, target, reason, drawn, silent);
        };
    }

    private static MessageKey messageFor(Result<EscalationOutcome, ModerationError> outcome) {
        return outcome.asValue()
                .map(landed -> switch (landed) {
                    case APPLIED -> ModerationMessageKey.MOD_WARN_ESCALATED;
                    case EXTENDED -> ModerationMessageKey.MOD_WARN_ESCALATED_EXTENDED;
                    case ALREADY_STRONGER -> ModerationMessageKey.MOD_WARN_ESCALATED_HELD;
                })
                .orElse(ModerationMessageKey.MOD_WARN_ESCALATION_FAILED);
    }
}
