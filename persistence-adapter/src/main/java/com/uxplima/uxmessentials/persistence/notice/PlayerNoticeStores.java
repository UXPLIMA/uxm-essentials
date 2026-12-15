package com.uxplima.uxmessentials.persistence.notice;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PendingPlayerNotices;

public final class PlayerNoticeStores {

    private PlayerNoticeStores() {}

    public static PendingPlayerNotices pending(Persistence persistence, Logger log, int keptPerPlayer) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqPendingPlayerNotices(persistence.dsl(), log, keptPerPlayer);
    }
}
