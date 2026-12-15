package com.uxplima.uxmessentials.moderation.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.port.SanctionHistory;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.SanctionHistoryEntry;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ReviewStaffHistory {

    private final SanctionHistory history;
    private final PlayerLookup players;
    private final Notifier notifier;

    public ReviewStaffHistory(SanctionHistory history, PlayerLookup players, Notifier notifier) {
        this.history = Objects.requireNonNull(history, "history");
        this.players = Objects.requireNonNull(players, "players");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void show(PlayerRef viewer, PlayerRef staff) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(staff, "staff");
        List<SanctionHistoryEntry> rows = history.recentByActor(staff.uuid(), ReviewBanHistory.PAGE_LIMIT);
        if (rows.isEmpty()) {
            notifier.send(viewer, ModerationMessageKey.MOD_STAFFHISTORY_EMPTY, Map.of("staff", staff.name()));
            return;
        }
        notifier.send(
                viewer,
                ModerationMessageKey.MOD_STAFFHISTORY_HEADER,
                Map.of("staff", staff.name(), "count", Integer.toString(rows.size())));
        rows.forEach(
                row -> notifier.send(viewer, ModerationMessageKey.MOD_STAFFHISTORY_ENTRY, entry(viewer, staff, row)));
    }

    private Map<String, String> entry(PlayerRef viewer, PlayerRef staff, SanctionHistoryEntry row) {
        String target = players.findByUuid(row.target())
                .map(PlayerRef::name)
                .orElseGet(() -> row.target().toString());
        return Map.of(
                "staff", staff.name(),
                "action", SanctionHistoryLine.label(row.action()),
                "target", target,
                "reason", SanctionReasons.shown(notifier::render, viewer, row.reason(), row.drawnReason()),
                "when", row.at().toString());
    }
}
