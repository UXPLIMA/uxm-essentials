package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.application.port.ModerationAudit;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.domain.IpBan;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.TempbanState;
import com.uxplima.uxmessentials.shared.application.IpAlts;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public final class LoginEnforcement {

    private final ModerationRepository repository;
    private final IpAlts ipAlts;
    private final Notifier notifier;
    private final ModerationAudit audit;
    private final Clock clock;
    private final CaseVariantSanctions caseVariants;
    private final CarryOver carryOver;
    private final boolean refuseCaseVariants;

    public LoginEnforcement(
            ModerationRepository repository, IpAlts ipAlts, Notifier notifier, ModerationAudit audit, Clock clock) {
        this(repository, ipAlts, notifier, audit, clock, CaseVariantSanctions.none(repository), CarryOver.NONE, false);
    }

    public LoginEnforcement(
            ModerationRepository repository,
            IpAlts ipAlts,
            Notifier notifier,
            ModerationAudit audit,
            Clock clock,
            CaseVariantSanctions caseVariants,
            CarryOver carryOver,
            boolean refuseCaseVariants) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.ipAlts = Objects.requireNonNull(ipAlts, "ipAlts");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.caseVariants = Objects.requireNonNull(caseVariants, "caseVariants");
        this.carryOver = Objects.requireNonNull(carryOver, "carryOver");
        this.refuseCaseVariants = refuseCaseVariants;
    }

    public Standing read(PlayerRef who, String ip) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(ip, "ip");
        Instant now = clock.instant();
        return new Standing(
                who,
                ip,
                repository.isLockedDown(),
                repository.loadTempban(who),
                ipAlts.isRelay(ip) ? Optional.empty() : repository.activeIpBan(ip, now),
                ipAlts.onAddress(ip, who.uuid()),
                caseVariants.atLogin(who, ip, now));
    }

    public void carryOver(Standing standing) {
        Objects.requireNonNull(standing, "standing");
        carryOver.carryOver(standing.who(), standing.inherited());
    }

    public Decision decide(Standing standing, boolean hasBypass, boolean exempt) {
        Objects.requireNonNull(standing, "standing");
        PlayerRef who = standing.who();
        Instant now = clock.instant();
        if (standing.lockedDown() && !hasBypass) {
            return Decision.deny(render(who, ModerationMessageKey.MOD_LOCKDOWN_KICK, Map.of()));
        }
        if (standing.tempban() instanceof TempbanState.Active ban && ban.isActiveAt(now)) {
            return Decision.deny(BanScreen.of(ban, now).render(notifier, who));
        }
        if (standing.inherited().ban() instanceof TempbanState.Active ban && ban.isActiveAt(now)) {
            return Decision.deny(BanScreen.of(ban, now).render(notifier, who));
        }
        Optional<IpBan> ipBan = standing.ipBan().filter(ban -> !exempt && ban.isActiveAt(now));
        if (ipBan.isPresent()) {
            IpBan ban = ipBan.get();
            return Decision.deny(render(
                    who,
                    ModerationMessageKey.BANIP_KICK,
                    Map.of("reason", SanctionReasons.shown(notifier::render, who, ban.reason(), ban.drawnReason()))));
        }
        CaseVariantSanctions.Inherited inherited = standing.inherited();
        if (refuseCaseVariants && !inherited.known() && !inherited.variants().isEmpty()) {
            return Decision.deny(render(
                    who,
                    ModerationMessageKey.MOD_LOGIN_NAME_VARIANT,
                    Map.of("player", who.name(), "matches", spellings(inherited.variants()))));
        }
        return Decision.allow();
    }

    private static String spellings(List<PlayerRef> variants) {
        TreeSet<String> names = new TreeSet<>();
        for (PlayerRef variant : variants) {
            names.add(variant.name());
        }
        return String.join(", ", names);
    }

    public void record(Standing standing, boolean refused) {
        Objects.requireNonNull(standing, "standing");
        if (refused) {
            repository.touchSeen(standing.who(), Optional.of(standing.ip()), clock.instant());
        }
        if (refused || !standing.alts().isEmpty()) {
            audit.altDetected(standing.who().uuid(), standing.ip(), standing.alts(), refused);
        }
    }

    private String render(PlayerRef who, MessageKey key, Map<String, String> ph) {
        return notifier.render(who, key, ph);
    }

    @FunctionalInterface
    public interface CarryOver {

        CarryOver NONE = (who, inherited) -> {};

        void carryOver(PlayerRef who, CaseVariantSanctions.Inherited inherited);
    }

    public record Standing(
            PlayerRef who,
            String ip,
            boolean lockedDown,
            TempbanState tempban,
            Optional<IpBan> ipBan,
            List<UUID> alts,
            CaseVariantSanctions.Inherited inherited) {

        public Standing {
            Objects.requireNonNull(who, "who");
            Objects.requireNonNull(ip, "ip");
            Objects.requireNonNull(tempban, "tempban");
            Objects.requireNonNull(ipBan, "ipBan");
            alts = List.copyOf(alts);
            Objects.requireNonNull(inherited, "inherited");
        }
    }

    public record Decision(boolean allowed, boolean retry, Optional<String> kickReason) {

        public Decision {
            Objects.requireNonNull(kickReason, "kickReason");
        }

        static Decision allow() {
            return new Decision(true, false, Optional.empty());
        }

        static Decision deny(String reason) {
            return new Decision(false, false, Optional.of(reason));
        }

        static Decision retryLater(String reason) {
            return new Decision(false, true, Optional.of(reason));
        }
    }
}
