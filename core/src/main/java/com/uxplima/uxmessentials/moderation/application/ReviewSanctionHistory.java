package com.uxplima.uxmessentials.moderation.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.port.SanctionHistory;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.SanctionHistoryEntry;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ReviewSanctionHistory {

    private final SanctionHistory history;
    private final Notifier notifier;

    public ReviewSanctionHistory(SanctionHistory history, Notifier notifier) {
        this.history = Objects.requireNonNull(history, "history");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void show(PlayerRef viewer, PlayerRef target) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");
        List<SanctionHistoryEntry> rows = history.recentForTarget(target.uuid(), ReviewBanHistory.PAGE_LIMIT);
        if (rows.isEmpty()) {
            notifier.send(viewer, ModerationMessageKey.MOD_HISTORY_EMPTY, Map.of("player", target.name()));
            return;
        }
        notifier.send(
                viewer,
                ModerationMessageKey.MOD_HISTORY_HEADER,
                Map.of("player", target.name(), "count", Integer.toString(rows.size())));
        rows.forEach(row -> notifier.send(
                viewer, ModerationMessageKey.MOD_HISTORY_ENTRY, SanctionHistoryLine.of(notifier, viewer, row)));
    }
}
