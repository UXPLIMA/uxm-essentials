package com.uxplima.uxmessentials.moderation.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.port.SanctionHistory;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.SanctionHistoryEntry;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ReviewMuteHistory {

    private final SanctionHistory history;
    private final Notifier notifier;

    public ReviewMuteHistory(SanctionHistory history, Notifier notifier) {
        this.history = Objects.requireNonNull(history, "history");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void review(PlayerRef actor, PlayerRef target) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        List<SanctionHistoryEntry> rows = history.muteHistory(target.uuid(), ReviewBanHistory.PAGE_LIMIT);
        if (rows.isEmpty()) {
            notifier.send(actor, ModerationMessageKey.MUTEHISTORY_EMPTY, Map.of("player", target.name()));
            return;
        }
        notifier.send(
                actor,
                ModerationMessageKey.MUTEHISTORY_HEADER,
                Map.of("player", target.name(), "count", Integer.toString(rows.size())));
        rows.forEach(row -> notifier.send(
                actor, ModerationMessageKey.MUTEHISTORY_ENTRY, SanctionHistoryLine.of(notifier, actor, row)));
    }
}
