package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.application.port.CaseCopies;
import com.uxplima.uxmessentials.moderation.application.port.JailSync;
import com.uxplima.uxmessentials.moderation.application.port.ModerationAudit;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.SanctionSync;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.DrawnReason;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.JailState;
import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.moderation.domain.SeenRecord;
import com.uxplima.uxmessentials.moderation.domain.event.ModerationEvent;
import com.uxplima.uxmessentials.moderation.domain.event.MuteInherited;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerMuted;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerUnjailed;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerUnmuted;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class CaseVariantCopies {

    static final PlayerRef SYSTEM_ACTOR = PlayerRef.system("system");

    private static final String ORIGINAL_LIFTED = "original-lifted";

    private final ModerationRepository repository;
    private final CaseCopies copies;
    private final Notifier notifier;
    private final SanctionHistoryRecorder history;
    private final Sanctions sanctions;
    private final SanctionSync sync;
    private final JailSync jailSync;
    private final DomainEventPublisher events;
    private final ModerationAudit audit;
    private final Clock clock;

    public CaseVariantCopies(
            ModerationRepository repository,
            CaseCopies copies,
            Notifier notifier,
            SanctionHistoryRecorder history,
            Sanctions sanctions,
            SanctionSync sync,
            JailSync jailSync,
            DomainEventPublisher events,
            ModerationAudit audit,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.copies = Objects.requireNonNull(copies, "copies");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.history = Objects.requireNonNull(history, "history");
        this.sanctions = Objects.requireNonNull(sanctions, "sanctions");
        this.sync = Objects.requireNonNull(sync, "sync");
        this.jailSync = Objects.requireNonNull(jailSync, "jailSync");
        this.events = Objects.requireNonNull(events, "events");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void carryOver(PlayerRef who, CaseVariantSanctions.Inherited inherited) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(inherited, "inherited");
        Instant now = clock.instant();
        Optional<PlayerRef> muteFrom =
                inherited.muteFrom().filter(from -> inherited.mute().isActiveAt(now));
        Optional<PlayerRef> jailFrom =
                inherited.jailFrom().filter(from -> inherited.jail().isActiveAt(now));
        if (muteFrom.isEmpty() && jailFrom.isEmpty()) {
            return;
        }
        muteFrom.ifPresent(from -> {
            MuteState own = repository.loadMute(who);
            if (!own.isActiveAt(now) && giveMute(who, own, inherited.mute(), from)) {
                events.publish(new MuteInherited(who, from, repository.loadMute(who), now));
            }
        });
        if (jailFrom.isPresent()
                && inherited.jail() instanceof JailState.Active held
                && !repository.loadJail(who).isActiveAt(now)) {
            copies.copyJail(
                    who,
                    held,
                    now,
                    new CaseCopies.Copy(
                            who.uuid(), CaseCopies.Kind.JAIL, jailFrom.get().uuid(), held.issuedAt()));
        }
    }

    public void onEvent(ModerationEvent event) {
        Objects.requireNonNull(event, "event");
        switch (event) {
            case PlayerUnmuted unmuted -> liftMutes(unmuted.target());
            case PlayerUnjailed unjailed -> liftJails(unjailed.target());
            case PlayerMuted muted -> followMute(muted.target(), muted.mute());
            default -> {}
        }
    }

    private boolean giveMute(PlayerRef who, MuteState current, MuteState original, PlayerRef from) {
        DrawnReason drawn = DrawnReason.inherited(from.name(), reason(original));
        Optional<String> text = Optional.of(SanctionReasons.capped(notifier.render(who, drawn.line(), drawn.args())));
        MuteState copy =
                switch (original) {
                    case MuteState.Permanent permanent ->
                        MuteState.permanent(permanent.issuer(), text, permanent.issuedAt(), Optional.of(drawn));
                    case MuteState.Timed timed ->
                        MuteState.timed(timed.until(), timed.issuer(), text, timed.issuedAt(), Optional.of(drawn));
                    case MuteState.None none -> none;
                };
        if (copy instanceof MuteState.None) {
            return false;
        }
        Instant issuedAt = CaseVariantSanctions.issuedAt(copy);
        CaseCopies.Copy record = new CaseCopies.Copy(who.uuid(), CaseCopies.Kind.MUTE, from.uuid(), issuedAt);
        if (!copies.copyMute(who, current, copy, clock.instant(), record)) {
            return false;
        }
        history.inheritedMute(issuer(copy), who, drawn, text, copy.expiry());
        return true;
    }

    private void liftMutes(PlayerRef origin) {
        Instant now = clock.instant();
        for (CaseCopies.Copy copy : copies.madeFrom(origin.uuid(), CaseCopies.Kind.MUTE)) {
            PlayerRef holder = named(copy.target());
            MuteState held = repository.loadMute(holder);
            if (!isCopy(held, copy, now)) {
                continue;
            }
            repository.saveMute(holder, MuteState.none());
            history.unmute(SYSTEM_ACTOR, holder);
            events.publish(new PlayerUnmuted(holder, now));
            sync.muteChanged(holder);
            audit.unmuted(SYSTEM_ACTOR, holder, true, Optional.of(ORIGINAL_LIFTED));
        }
    }

    private void liftJails(PlayerRef origin) {
        Instant now = clock.instant();
        for (CaseCopies.Copy copy : copies.madeFrom(origin.uuid(), CaseCopies.Kind.JAIL)) {
            PlayerRef holder = named(copy.target());
            if (!(repository.loadJail(holder) instanceof JailState.Active held)
                    || !held.isActiveAt(now)
                    || !held.issuedAt().equals(copy.issuedAt())) {
                continue;
            }
            repository.saveJail(holder, JailState.none());
            sanctions.releaseFromJail(holder);
            jailSync.jailChanged(holder, false);
            events.publish(new PlayerUnjailed(holder, now));
            audit.unjailed(SYSTEM_ACTOR, holder, true, Optional.of(ORIGINAL_LIFTED));
        }
    }

    private void followMute(PlayerRef origin, MuteState replacement) {
        Instant now = clock.instant();
        if (!replacement.isActiveAt(now)) {
            return;
        }
        Instant replacedAt = CaseVariantSanctions.issuedAt(replacement);
        for (CaseCopies.Copy copy : copies.madeFrom(origin.uuid(), CaseCopies.Kind.MUTE)) {
            if (copy.issuedAt().equals(replacedAt)) {
                continue;
            }
            PlayerRef holder = named(copy.target());
            MuteState held = repository.loadMute(holder);
            if (isCopy(held, copy, now) && giveMute(holder, held, replacement, origin)) {
                events.publish(new MuteInherited(holder, origin, repository.loadMute(holder), now));
                sync.muteChanged(holder);
            }
        }
    }

    private static boolean isCopy(MuteState held, CaseCopies.Copy copy, Instant now) {
        return held.isActiveAt(now) && CaseVariantSanctions.issuedAt(held).equals(copy.issuedAt());
    }

    private PlayerRef named(UUID account) {
        PlayerRef bare = new PlayerRef(account, account.toString());
        return repository.seen(bare).map(SeenRecord::player).orElse(bare);
    }

    private static Optional<String> reason(MuteState mute) {
        return switch (mute) {
            case MuteState.Permanent permanent -> permanent.reason();
            case MuteState.Timed timed -> timed.reason();
            case MuteState.None none -> Optional.empty();
        };
    }

    private static Issuer issuer(MuteState mute) {
        return switch (mute) {
            case MuteState.Permanent permanent -> permanent.issuer();
            case MuteState.Timed timed -> timed.issuer();
            case MuteState.None none -> throw new IllegalArgumentException("a lifted mute has no issuer");
        };
    }
}
