package com.uxplima.uxmessentials.shared.application.port;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerNotice;

public interface PendingPlayerNotices {

    void keep(PlayerNotice notice);

    List<PlayerNotice> take(UUID recipient);

    int purgeOlderThan(Instant cutoff);
}
