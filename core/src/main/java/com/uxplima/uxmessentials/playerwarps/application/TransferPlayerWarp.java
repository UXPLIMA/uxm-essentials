package com.uxplima.uxmessentials.playerwarps.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.WarpCapability;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class TransferPlayerWarp {

    private final PlayerWarpRepository repository;
    private final WarpAuthorization authorization;
    private final PlayerWarpQuota quota;
    private final PlayerWarpWorldLimit worldLimit;
    private final Notifier notifier;
    private final Clock clock;

    public TransferPlayerWarp(
            PlayerWarpRepository repository,
            WarpAuthorization authorization,
            PlayerWarpQuota quota,
            PlayerWarpWorldLimit worldLimit,
            Notifier notifier,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.authorization = Objects.requireNonNull(authorization, "authorization");
        this.quota = Objects.requireNonNull(quota, "quota");
        this.worldLimit = Objects.requireNonNull(worldLimit, "worldLimit");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Result<Unit, PlayerWarpError> transfer(PlayerRef actor, PlayerWarpName name, PlayerRef newOwner) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(newOwner, "newOwner");
        Optional<PlayerWarp> found = repository.findByName(name);
        if (found.isEmpty()) {
            notifier.send(actor, PlayerWarpError.NOT_FOUND.messageKey(), Map.of("warp", name.value()));
            return Result.err(PlayerWarpError.NOT_FOUND);
        }
        PlayerWarp warp = found.get();
        if (!authorization.allows(warp, actor.uuid(), WarpCapability.TRANSFER)) {
            notifier.send(actor, PlayerWarpError.NO_PERMISSION.messageKey(), Map.of("warp", name.value()));
            return Result.err(PlayerWarpError.NO_PERMISSION);
        }
        if (isSponsored(warp)) {
            notifier.send(actor, PlayerWarpError.SPONSORED_LOCKED.messageKey(), Map.of("warp", name.value()));
            return Result.err(PlayerWarpError.SPONSORED_LOCKED);
        }
        if (!warp.owner().equals(newOwner) && !hasRoomFor(newOwner, warp)) {
            notifier.send(
                    actor,
                    PlayerwarpsMessageKey.PWARP_TRANSFER_LIMIT_REACHED,
                    Map.of("warp", name.value(), "player", newOwner.name()));
            return Result.err(PlayerWarpError.LIMIT_REACHED);
        }
        repository.save(warp.transferredTo(newOwner, newOwner.name(), clock.instant()));
        notifier.send(
                actor,
                PlayerwarpsMessageKey.PWARP_TRANSFERRED,
                Map.of("warp", name.value(), "player", newOwner.name()));
        return Result.ok();
    }

    public Result<Unit, PlayerWarpError> adminSetOwner(PlayerWarpId id, PlayerRef newOwner) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(newOwner, "newOwner");
        Optional<PlayerWarp> found = repository.findById(id);
        if (found.isEmpty()) {
            return Result.err(PlayerWarpError.NOT_FOUND);
        }
        PlayerWarp warp = found.get();
        if (isSponsored(warp)) {
            return Result.err(PlayerWarpError.SPONSORED_LOCKED);
        }
        repository.save(warp.transferredTo(newOwner, newOwner.name(), clock.instant()));
        return Result.ok();
    }

    private boolean hasRoomFor(PlayerRef newOwner, PlayerWarp warp) {
        int owned = repository.ownedBy(newOwner).size();
        return !quota.resolve(newOwner).isReachedAt(owned)
                && worldLimit.hasRoom(newOwner, warp.location().world());
    }

    private boolean isSponsored(PlayerWarp warp) {
        return warp.sponsorship()
                .map(sponsorship -> sponsorship.isActiveAt(clock.instant()))
                .orElse(false);
    }
}
