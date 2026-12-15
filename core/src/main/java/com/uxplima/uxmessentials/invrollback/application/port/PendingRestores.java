package com.uxplima.uxmessentials.invrollback.application.port;

import java.util.List;
import java.util.UUID;

import com.uxplima.uxmessentials.invrollback.domain.Snapshot;

public interface PendingRestores {

    void keep(UUID player, Snapshot snapshot);

    List<Snapshot> take(UUID player);
}
