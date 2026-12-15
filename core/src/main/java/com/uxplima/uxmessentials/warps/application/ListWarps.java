package com.uxplima.uxmessentials.warps.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpsMessageKey;

public final class ListWarps {

    private final WarpRepository repository;
    private final Permissions permissions;
    private final Notifier notifier;

    public ListWarps(WarpRepository repository, Permissions permissions, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public List<Warp> available(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        return repository.all().stream().filter(warp -> canUse(viewer, warp)).toList();
    }

    public List<Warp> list(PlayerRef viewer) {
        Objects.requireNonNull(viewer, "viewer");
        List<Warp> visible = available(viewer);
        if (visible.isEmpty()) {
            notifier.send(viewer, WarpsMessageKey.WARP_LIST_EMPTY);
            return visible;
        }
        notifier.send(viewer, WarpsMessageKey.WARP_LIST_HEADER, Map.of("count", Integer.toString(visible.size())));
        for (Warp warp : visible) {
            notifier.send(
                    viewer,
                    WarpsMessageKey.WARP_LIST_ENTRY,
                    Map.of("warp", warp.name().value()));
        }
        return visible;
    }

    private boolean canUse(PlayerRef viewer, Warp warp) {
        if (!permissions.has(viewer, WarpAccess.useNode(warp.name()))) {
            return false;
        }
        return warp.requiredPermission()
                .map(node -> permissions.has(viewer, node))
                .orElse(true);
    }
}
