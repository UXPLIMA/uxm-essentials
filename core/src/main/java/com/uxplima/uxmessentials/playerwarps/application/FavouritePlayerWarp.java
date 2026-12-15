package com.uxplima.uxmessentials.playerwarps.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.WarpFavouriteStore;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class FavouritePlayerWarp {

    private final PlayerWarpRepository repository;
    private final WarpFavouriteStore favourites;
    private final Notifier notifier;

    public FavouritePlayerWarp(PlayerWarpRepository repository, WarpFavouriteStore favourites, Notifier notifier) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.favourites = Objects.requireNonNull(favourites, "favourites");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Result<Unit, PlayerWarpError> favourite(PlayerRef actor, PlayerWarpName name) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Optional<PlayerWarpId> resolved = resolve(actor, name);
        if (resolved.isEmpty()) {
            return Result.err(PlayerWarpError.NOT_FOUND);
        }
        PlayerWarpId id = resolved.get();
        if (favourites.contains(actor.uuid(), id)) {
            notifier.send(actor, PlayerwarpsMessageKey.PWARP_ALREADY_FAVOURITED, Map.of("warp", name.value()));
            return Result.ok();
        }
        favourites.add(actor.uuid(), id);
        repository.refreshFavouriteCount(id);
        notifier.send(actor, PlayerwarpsMessageKey.PWARP_FAVOURITED, Map.of("warp", name.value()));
        return Result.ok();
    }

    public Result<Unit, PlayerWarpError> unfavourite(PlayerRef actor, PlayerWarpName name) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Optional<PlayerWarpId> resolved = resolve(actor, name);
        if (resolved.isEmpty()) {
            return Result.err(PlayerWarpError.NOT_FOUND);
        }
        PlayerWarpId id = resolved.get();
        if (!favourites.contains(actor.uuid(), id)) {
            notifier.send(actor, PlayerwarpsMessageKey.PWARP_NOT_FAVOURITED, Map.of("warp", name.value()));
            return Result.ok();
        }
        favourites.remove(actor.uuid(), id);
        repository.refreshFavouriteCount(id);
        notifier.send(actor, PlayerwarpsMessageKey.PWARP_UNFAVOURITED, Map.of("warp", name.value()));
        return Result.ok();
    }

    private Optional<PlayerWarpId> resolve(PlayerRef actor, PlayerWarpName name) {
        Optional<PlayerWarp> found = repository.findByName(name);
        if (found.isEmpty()) {
            notifier.send(actor, PlayerWarpError.NOT_FOUND.messageKey(), Map.of("warp", name.value()));
            return Optional.empty();
        }
        return Optional.of(found.get().id().orElseThrow());
    }
}
