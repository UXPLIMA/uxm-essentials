package com.uxplima.uxmessentials.warps.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpError;
import com.uxplima.uxmessentials.warps.domain.WarpName;
import com.uxplima.uxmessentials.warps.domain.WarpsMessageKey;

public final class WarpInfo {

    private final WarpRepository repository;
    private final Notifier notifier;

    public WarpInfo(WarpRepository repository, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, WarpError> show(PlayerRef viewer, WarpName name) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(name, "name");
        Optional<Warp> warp = repository.find(name);
        if (warp.isEmpty()) {
            notifier.send(viewer, WarpError.NOT_FOUND.messageKey(), Map.of("warp", name.value()));
            return Result.err(WarpError.NOT_FOUND);
        }
        render(viewer, warp.get());
        return Result.ok();
    }

    private void render(PlayerRef viewer, Warp warp) {
        notifier.send(
                viewer,
                WarpsMessageKey.WARP_INFO_HEADER,
                Map.of("warp", warp.name().value()));
        notifier.send(
                viewer,
                WarpsMessageKey.WARP_INFO_OWNER,
                Map.of("owner", warp.owner().name()));
        notifier.send(
                viewer,
                WarpsMessageKey.WARP_INFO_CREATED,
                Map.of("epochMillis", Long.toString(warp.createdAt().toEpochMilli())));
        notifier.send(
                viewer,
                WarpsMessageKey.WARP_INFO_COST,
                Map.of("cost", warp.cost().amount().toPlainString()));
        warp.requiredPermission()
                .ifPresent(node ->
                        notifier.send(viewer, WarpsMessageKey.WARP_INFO_PERMISSION, Map.of("permission", node)));
    }
}
