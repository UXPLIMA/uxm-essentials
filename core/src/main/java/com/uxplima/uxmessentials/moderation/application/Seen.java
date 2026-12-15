package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.SeenVisibility;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.moderation.domain.SeenRecord;
import com.uxplima.uxmessentials.shared.application.IpAlts;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class Seen {

    private final ModerationRepository repository;
    private final IpAlts ipAlts;
    private final PlayerLookup players;
    private final Notifier notifier;
    private final boolean censorIp;
    private final Clock clock;
    private final LiveTargetCheck live;
    private final NetworkPresence presence;
    private final SeenVisibility visibility;

    public Seen(
            ModerationRepository repository,
            IpAlts ipAlts,
            PlayerLookup players,
            Notifier notifier,
            boolean censorIp,
            Clock clock,
            NetworkPresence presence,
            SeenVisibility visibility) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.ipAlts = Objects.requireNonNull(ipAlts, "ipAlts");
        this.players = Objects.requireNonNull(players, "players");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.censorIp = censorIp;
        this.clock = Objects.requireNonNull(clock, "clock");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.visibility = Objects.requireNonNull(visibility, "visibility");
        this.live = new LiveTargetCheck(presence);
    }

    public record Lookup(
            PlayerRef actor,
            PlayerRef target,
            Optional<String> elsewhere,
            boolean here,
            boolean hiddenHere,
            int seeLevel) {

        public Lookup {
            Objects.requireNonNull(actor, "actor");
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(elsewhere, "elsewhere");
        }
    }

    public void seen(PlayerRef actor, PlayerRef target) {
        report(look(actor, target));
    }

    public Lookup look(PlayerRef actor, PlayerRef target) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        boolean here = players.isOnline(target.uuid());
        int seeLevel = visibility.seeLevel(actor);
        boolean hiddenHere = here && visibility.isHiddenHere(actor, seeLevel, target);
        return new Lookup(actor, target, live.elsewhere(target), here, hiddenHere, seeLevel);
    }

    public void report(Lookup lookup) {
        Objects.requireNonNull(lookup, "lookup");
        PlayerRef actor = lookup.actor();
        PlayerRef target = lookup.target();
        Optional<String> elsewhere = lookup.elsewhere();
        boolean here = lookup.here();
        if (lookup.hiddenHere() || (elsewhere.isPresent() && visibility.isHiddenElsewhere(lookup.seeLevel(), target))) {
            reportLastSeen(actor, target);
            return;
        }
        if (elsewhere.isPresent()) {
            notifier.send(
                    actor,
                    ModerationMessageKey.SEEN_ONLINE_ELSEWHERE,
                    Map.of("player", target.name(), "server", elsewhere.get()));
            return;
        }
        Optional<SeenRecord> record = repository.seen(target);
        if (here) {
            String first =
                    record.map(SeenRecord::firstSeen).orElseGet(clock::instant).toString();
            notifier.send(
                    actor,
                    ModerationMessageKey.SEEN_ONLINE_HERE,
                    Map.of("player", target.name(), "first", first, "server", presence.localServer()));
            return;
        }
        reportLastSeen(actor, target, record);
    }

    private void reportLastSeen(PlayerRef actor, PlayerRef target) {
        reportLastSeen(actor, target, repository.seen(target));
    }

    private void reportLastSeen(PlayerRef actor, PlayerRef target, Optional<SeenRecord> record) {
        if (record.isEmpty()) {
            notifier.send(actor, ModerationMessageKey.SEEN_NEVER, Map.of("player", target.name()));
            return;
        }
        notifier.send(actor, ModerationMessageKey.SEEN_REPORT, seenPlaceholders(record.get()));
    }

    public void seenIp(PlayerRef actor, PlayerRef target) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Optional<String> ip = repository.seen(target).flatMap(SeenRecord::lastIp);
        if (ip.isEmpty()) {
            notifier.send(actor, ModerationMessageKey.SEENIP_NO_IP, Map.of("player", target.name()));
            return;
        }
        notifier.send(
                actor, ModerationMessageKey.SEENIP_REPORT, Map.of("player", target.name(), "ip", render(ip.get())));
        reportAlts(actor, ip.get(), target.uuid());
    }

    private String render(String ip) {
        if (!censorIp) {
            return ip;
        }
        int firstDot = ip.indexOf('.');
        if (firstDot > 0) {
            return ip.substring(0, firstDot) + ".*.*.*";
        }
        int firstColon = ip.indexOf(':');
        if (firstColon > 0) {
            return ip.substring(0, firstColon) + ":*";
        }
        return "*.*.*.*";
    }

    private void reportAlts(PlayerRef actor, String ip, UUID self) {
        List<UUID> alts = ipAlts.onAddress(ip, self);
        if (!alts.isEmpty()) {
            notifier.send(actor, ModerationMessageKey.SEENIP_ALTS, Map.of("alts", names(alts)));
        }
    }

    private String names(List<UUID> alts) {
        return alts.stream()
                .map(uuid -> players.findByUuid(uuid).map(PlayerRef::name).orElseGet(uuid::toString))
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
    }

    private Map<String, String> seenPlaceholders(SeenRecord record) {
        String ago = SanctionDuration.format(Duration.between(record.lastSeen(), clock.instant()));
        return Map.of(
                "player", record.player().name(), "first", record.firstSeen().toString(), "ago", ago);
    }
}
