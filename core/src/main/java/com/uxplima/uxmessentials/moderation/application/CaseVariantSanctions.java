package com.uxplima.uxmessentials.moderation.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.application.port.CaseCopies;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.NameHolders;
import com.uxplima.uxmessentials.moderation.domain.JailState;
import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.moderation.domain.SeenRecord;
import com.uxplima.uxmessentials.moderation.domain.TempbanState;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.Nullable;

public final class CaseVariantSanctions {

    public enum Reach {
        NEWER,
        NEWER_OR_ADDRESS,
        ALL;

        public static Reach parse(String raw, Logger log) {
            Objects.requireNonNull(raw, "raw");
            Objects.requireNonNull(log, "log");
            String wanted = raw.strip().toUpperCase(Locale.ROOT).replace('-', '_');
            for (Reach reach : values()) {
                if (reach.name().equals(wanted)) {
                    return reach;
                }
            }
            log.warn(
                    "event=case_variant_sanctions_unknown value={} using=newer-or-address"
                            + " expected=newer|newer-or-address|all",
                    raw);
            return NEWER_OR_ADDRESS;
        }
    }

    @FunctionalInterface
    public interface AccountTraces {

        Optional<Instant> earliest(PlayerRef account);
    }

    @FunctionalInterface
    public interface AddressLinks {

        AddressLinks NONE = (account, address) -> Set.of();

        Set<UUID> sharing(UUID account, Optional<String> address);
    }

    private final ModerationRepository repository;
    private final NameHolders holders;
    private final Reach reach;
    private final CaseCopies copies;
    private final AccountTraces traces;
    private final AddressLinks links;

    public CaseVariantSanctions(ModerationRepository repository, NameHolders holders, Reach reach) {
        this(repository, holders, reach, CaseCopies.NONE);
    }

    public CaseVariantSanctions(ModerationRepository repository, NameHolders holders, Reach reach, CaseCopies copies) {
        this(
                repository,
                holders,
                reach,
                copies,
                account -> repository.seen(account).map(SeenRecord::firstSeen),
                AddressLinks.NONE);
    }

    public CaseVariantSanctions(
            ModerationRepository repository,
            NameHolders holders,
            Reach reach,
            CaseCopies copies,
            AccountTraces traces,
            AddressLinks links) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.holders = Objects.requireNonNull(holders, "holders");
        this.reach = Objects.requireNonNull(reach, "reach");
        this.copies = Objects.requireNonNull(copies, "copies");
        this.traces = Objects.requireNonNull(traces, "traces");
        this.links = Objects.requireNonNull(links, "links");
    }

    public static CaseVariantSanctions none(ModerationRepository repository) {
        return new CaseVariantSanctions(repository, NameHolders.NONE, Reach.NEWER);
    }

    public Inherited atLogin(PlayerRef who, String address, Instant now) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(address, "address");
        Objects.requireNonNull(now, "now");
        List<PlayerRef> underName = holders.underName(who.name());
        boolean known = underName.stream().anyMatch(holder -> holder.uuid().equals(who.uuid()));
        List<PlayerRef> variants = otherSpellings(who, underName);
        if (variants.isEmpty()) {
            return Inherited.nothing(known);
        }
        Reaching reaching = new Reaching(who, Optional.of(address));
        List<UUID> asked = new ArrayList<>();
        variants.forEach(variant -> asked.add(variant.uuid()));
        asked.add(who.uuid());
        Set<Sanction> held = new HashSet<>();
        Set<Sanction> givenBefore = new HashSet<>();
        for (CaseCopies.Copy copy : copies.heldBy(asked)) {
            if (copy.target().equals(who.uuid())) {
                givenBefore.add(new Sanction(copy.origin(), copy.kind(), copy.issuedAt()));
            } else {
                held.add(new Sanction(copy.target(), copy.kind(), copy.issuedAt()));
            }
        }
        Map<UUID, TempbanState> bans = repository.loadTempbans(variants);
        Map<UUID, MuteState> mutes = repository.loadMutes(variants);
        Map<UUID, JailState> jails = repository.loadJails(variants);
        TempbanState ban = TempbanState.none();
        MuteState mute = MuteState.none();
        Optional<PlayerRef> muteFrom = Optional.empty();
        JailState jail = JailState.none();
        Optional<PlayerRef> jailFrom = Optional.empty();
        for (PlayerRef variant : variants) {
            if (!ban.isActiveAt(now)
                    && bans.get(variant.uuid()) instanceof TempbanState.Active active
                    && active.isActiveAt(now)
                    && reaching.reaches(variant, active.issuedAt())) {
                ban = active;
            }
            MuteState variantMute = mutes.getOrDefault(variant.uuid(), MuteState.none());
            if (!mute.isActiveAt(now)
                    && variantMute.isActiveAt(now)
                    && reaching.reaches(variant, issuedAt(variantMute))
                    && original(variant, CaseCopies.Kind.MUTE, issuedAt(variantMute), held, givenBefore)) {
                mute = variantMute;
                muteFrom = Optional.of(variant);
            }
            if (!jail.isActiveAt(now)
                    && jails.get(variant.uuid()) instanceof JailState.Active active
                    && active.isActiveAt(now)
                    && reaching.reaches(variant, active.issuedAt())
                    && original(variant, CaseCopies.Kind.JAIL, active.issuedAt(), held, givenBefore)) {
                jail = active;
                jailFrom = Optional.of(variant);
            }
        }
        return new Inherited(variants, known, ban, mute, muteFrom, jail, jailFrom);
    }

    public List<PlayerRef> reachedBy(PlayerRef banned, Instant issuedAt) {
        Objects.requireNonNull(banned, "banned");
        Objects.requireNonNull(issuedAt, "issuedAt");
        List<PlayerRef> variants = otherSpellings(banned, holders.underName(banned.name()));
        if (reach == Reach.ALL || variants.isEmpty()) {
            return variants;
        }
        Set<UUID> sharing = reach == Reach.NEWER_OR_ADDRESS ? links.sharing(banned.uuid(), Optional.empty()) : Set.of();
        List<PlayerRef> reached = new ArrayList<>();
        for (PlayerRef variant : variants) {
            if (sharing.contains(variant.uuid()) || newerThan(traces.earliest(variant), issuedAt)) {
                reached.add(variant);
            }
        }
        return reached;
    }

    private static boolean original(
            PlayerRef variant, CaseCopies.Kind kind, Instant issuedAt, Set<Sanction> held, Set<Sanction> givenBefore) {
        Sanction sanction = new Sanction(variant.uuid(), kind, issuedAt);
        return !held.contains(sanction) && !givenBefore.contains(sanction);
    }

    private static boolean newerThan(Optional<Instant> earliest, Instant issuedAt) {
        return earliest.map(first -> first.isAfter(issuedAt)).orElse(true);
    }

    private final class Reaching {

        private final PlayerRef who;
        private final Optional<String> address;
        private Optional<Instant> earliest = Optional.empty();
        private boolean earliestRead;
        private @Nullable Set<UUID> sharing;

        Reaching(PlayerRef who, Optional<String> address) {
            this.who = who;
            this.address = address;
        }

        boolean reaches(PlayerRef variant, Instant issuedAt) {
            if (reach == Reach.ALL) {
                return true;
            }
            if (!earliestRead) {
                earliest = traces.earliest(who);
                earliestRead = true;
            }
            if (newerThan(earliest, issuedAt)) {
                return true;
            }
            if (reach != Reach.NEWER_OR_ADDRESS) {
                return false;
            }
            Set<UUID> linked = sharing;
            if (linked == null) {
                linked = links.sharing(who.uuid(), address);
                sharing = linked;
            }
            return linked.contains(variant.uuid());
        }
    }

    private static List<PlayerRef> otherSpellings(PlayerRef who, List<PlayerRef> underName) {
        return underName.stream()
                .filter(holder ->
                        !holder.uuid().equals(who.uuid()) && !holder.name().equals(who.name()))
                .toList();
    }

    private record Sanction(UUID account, CaseCopies.Kind kind, Instant issuedAt) {}

    static Instant issuedAt(MuteState mute) {
        return switch (mute) {
            case MuteState.Permanent permanent -> permanent.issuedAt();
            case MuteState.Timed timed -> timed.issuedAt();
            case MuteState.None none -> Instant.MAX;
        };
    }

    public record Inherited(
            List<PlayerRef> variants,
            boolean known,
            TempbanState ban,
            MuteState mute,
            Optional<PlayerRef> muteFrom,
            JailState jail,
            Optional<PlayerRef> jailFrom) {

        public Inherited {
            variants = List.copyOf(variants);
            Objects.requireNonNull(ban, "ban");
            Objects.requireNonNull(mute, "mute");
            Objects.requireNonNull(muteFrom, "muteFrom");
            Objects.requireNonNull(jail, "jail");
            Objects.requireNonNull(jailFrom, "jailFrom");
        }

        public static Inherited nothing() {
            return nothing(false);
        }

        static Inherited nothing(boolean known) {
            return new Inherited(
                    List.of(),
                    known,
                    TempbanState.none(),
                    MuteState.none(),
                    Optional.empty(),
                    JailState.none(),
                    Optional.empty());
        }
    }
}
