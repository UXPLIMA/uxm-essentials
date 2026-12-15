package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.domain.BanEntry;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ListBans {

    private static final int PAGE_LIMIT = 50;

    private final ModerationRepository repository;
    private final PlayerLookup players;
    private final Notifier notifier;
    private final Clock clock;

    public ListBans(ModerationRepository repository, PlayerLookup players, Notifier notifier, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.players = Objects.requireNonNull(players, "players");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void list(PlayerRef actor) {
        Objects.requireNonNull(actor, "actor");
        List<BanEntry> bans = repository.activeBans(clock.instant(), PAGE_LIMIT);
        if (bans.isEmpty()) {
            notifier.send(actor, ModerationMessageKey.BANLIST_EMPTY);
            return;
        }
        notifier.send(actor, ModerationMessageKey.BANLIST_HEADER, Map.of("count", Integer.toString(bans.size())));
        bans.forEach(ban -> notifier.send(actor, ModerationMessageKey.BANLIST_ENTRY, entry(actor, ban)));
    }

    private Map<String, String> entry(PlayerRef viewer, BanEntry ban) {
        String name = players.findByUuid(ban.target())
                .map(PlayerRef::name)
                .orElseGet(() -> ban.target().toString());
        return Map.of(
                "player",
                name,
                "issuer",
                ban.issuer().name(),
                "reason",
                SanctionReasons.shown(notifier::render, viewer, ban.reason(), ban.drawnReason()),
                "expires",
                Ban.endOf(ban)
                        .map(Instant::toString)
                        .orElseGet(() ->
                                notifier.fragment(viewer, ModerationMessageKey.MOD_GUI_VALUE_PERMANENT, Map.of())));
    }
}
