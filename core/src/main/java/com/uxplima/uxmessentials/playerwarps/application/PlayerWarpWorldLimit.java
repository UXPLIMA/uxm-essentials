package com.uxplima.uxmessentials.playerwarps.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpLimit;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.WorldBlacklist;
import com.uxplima.uxmessentials.shared.domain.WorldRef;

public final class PlayerWarpWorldLimit {

    private final PlayerWarpQuota quota;
    private final PlayerWarpRepository repository;
    private final Notifier notifier;
    private final WorldBlacklist worldBlacklist;

    public PlayerWarpWorldLimit(
            PlayerWarpQuota quota, PlayerWarpRepository repository, Notifier notifier, WorldBlacklist worldBlacklist) {
        this.quota = Objects.requireNonNull(quota, "quota");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.worldBlacklist = Objects.requireNonNull(worldBlacklist, "worldBlacklist");
    }

    public boolean admitsNew(PlayerRef actor, PlayerRef owner, WorldRef world) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(world, "world");
        if (hasRoom(owner, world)) {
            return true;
        }
        PlayerWarpLimit limit = quota.inWorld(owner, world).orElseThrow();
        notifier.send(
                actor,
                PlayerwarpsMessageKey.PWARP_WORLD_LIMIT_REACHED,
                Map.of("limit", Integer.toString(limit.cap()), "world", world.name()));
        return false;
    }

    public boolean hasRoom(PlayerRef owner, WorldRef world) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(world, "world");
        Optional<PlayerWarpLimit> limit = quota.inWorld(owner, world);
        return limit.isEmpty() || !limit.get().isReachedAt(ownedIn(owner, world));
    }

    public boolean admitsMove(PlayerRef actor, PlayerWarp warp, WorldRef to) {
        return refusesMove(actor, warp, to).isEmpty();
    }

    public Optional<PlayerWarpError> refusesMove(PlayerRef actor, PlayerWarp warp, WorldRef to) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(warp, "warp");
        Objects.requireNonNull(to, "to");
        if (worldBlacklist.bars(to)) {
            notifier.send(actor, PlayerWarpError.WORLD_BLACKLISTED.messageKey(), Map.of("world", to.name()));
            return Optional.of(PlayerWarpError.WORLD_BLACKLISTED);
        }
        if (warp.location().world().equals(to) || admitsNew(actor, warp.owner(), to)) {
            return Optional.empty();
        }
        return Optional.of(PlayerWarpError.LIMIT_REACHED);
    }

    private int ownedIn(PlayerRef owner, WorldRef world) {
        return Math.toIntExact(repository.ownedBy(owner).stream()
                .filter(warp -> warp.location().world().equals(world))
                .count());
    }
}
