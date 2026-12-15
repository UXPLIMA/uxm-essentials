package com.uxplima.uxmessentials.teleport.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.application.port.RequestRegistry;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;
import com.uxplima.uxmessentials.teleport.domain.TeleportRequest;

public final class ListPendingRequests {

    private final RequestRegistry requests;
    private final Notifier notifier;

    public ListPendingRequests(RequestRegistry requests, Notifier notifier) {
        this.requests = Objects.requireNonNull(requests, "requests");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public void list(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        List<TeleportRequest> pending = requests.pendingFor(viewer);
        if (pending.isEmpty()) {
            notifier.send(viewer, TeleportMessageKey.TPA_NONE_PENDING);
            return;
        }
        notifier.send(viewer, TeleportMessageKey.TPA_LIST_HEADER);
        for (TeleportRequest request : pending) {
            notifier.send(
                    viewer,
                    TeleportMessageKey.TPA_LIST_ENTRY,
                    Map.of("player", request.requester().name()));
        }
    }
}
