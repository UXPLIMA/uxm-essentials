package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.domain.JailEntry;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ListJailed {

    private static final int PAGE_LIMIT = 50;

    private final ModerationRepository repository;
    private final PlayerLookup players;
    private final Notifier notifier;
    private final Clock clock;

    public ListJailed(ModerationRepository repository, PlayerLookup players, Notifier notifier, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.players = Objects.requireNonNull(players, "players");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void list(PlayerRef actor) {
        Objects.requireNonNull(actor, "actor");
        List<JailEntry> jails = repository.activeJails(clock.instant(), PAGE_LIMIT);
        if (jails.isEmpty()) {
            notifier.send(actor, ModerationMessageKey.JAILEDLIST_EMPTY);
            return;
        }
        notifier.send(actor, ModerationMessageKey.JAILEDLIST_HEADER, Map.of("count", Integer.toString(jails.size())));
        jails.forEach(jail -> notifier.send(actor, ModerationMessageKey.JAILEDLIST_ENTRY, entry(actor, jail)));
    }

    private Map<String, String> entry(PlayerRef viewer, JailEntry jail) {
        String name = players.findByUuid(jail.target())
                .map(PlayerRef::name)
                .orElseGet(() -> jail.target().toString());
        return Map.of(
                "player", name,
                "jail", jail.jail(),
                "issuer", jail.issuer().name(),
                "reason", SanctionReasons.shown(notifier::render, viewer, jail.reason(), Optional.empty()),
                "remaining", remaining(viewer, jail));
    }

    private String remaining(PlayerRef viewer, JailEntry jail) {
        if (jail.remaining().isPresent()) {
            return SanctionDuration.format(jail.remaining().orElseThrow());
        }
        return jail.until()
                .map(java.time.Instant::toString)
                .orElseGet(() -> notifier.fragment(viewer, ModerationMessageKey.MOD_GUI_VALUE_PERMANENT, Map.of()));
    }
}
