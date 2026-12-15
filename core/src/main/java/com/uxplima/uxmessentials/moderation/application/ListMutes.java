package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.MuteEntry;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ListMutes {

    private static final int PAGE_LIMIT = 50;

    private final ModerationRepository repository;
    private final PlayerLookup players;
    private final Notifier notifier;
    private final Clock clock;

    public ListMutes(ModerationRepository repository, PlayerLookup players, Notifier notifier, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.players = Objects.requireNonNull(players, "players");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void list(PlayerRef actor) {
        Objects.requireNonNull(actor, "actor");
        List<MuteEntry> mutes = repository.activeMutes(clock.instant(), PAGE_LIMIT);
        if (mutes.isEmpty()) {
            notifier.send(actor, ModerationMessageKey.MUTELIST_EMPTY);
            return;
        }
        notifier.send(actor, ModerationMessageKey.MUTELIST_HEADER, Map.of("count", Integer.toString(mutes.size())));
        mutes.forEach(mute -> notifier.send(actor, ModerationMessageKey.MUTELIST_ENTRY, entry(actor, mute)));
    }

    private Map<String, String> entry(PlayerRef viewer, MuteEntry mute) {
        String name = players.findByUuid(mute.target())
                .map(PlayerRef::name)
                .orElseGet(() -> mute.target().toString());
        String expires = mute.until()
                .map(java.time.Instant::toString)
                .orElseGet(() -> notifier.fragment(viewer, ModerationMessageKey.MOD_GUI_VALUE_PERMANENT, Map.of()));
        return Map.of(
                "player",
                name,
                "issuer",
                mute.issuer().name(),
                "reason",
                SanctionReasons.shown(notifier::render, viewer, mute.reason(), mute.drawnReason()),
                "expires",
                expires);
    }
}
