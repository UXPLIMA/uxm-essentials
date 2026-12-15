package com.uxplima.uxmessentials.playerwarps.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.WarpAccess;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class SetPlayerWarpVisibility {

    private final PlayerWarpRepository repository;
    private final Notifier notifier;
    private final Clock clock;

    public SetPlayerWarpVisibility(PlayerWarpRepository repository, Notifier notifier, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Result<Unit, PlayerWarpError> setPublic(PlayerRef owner, PlayerWarpName name) {
        return apply(owner, name, WarpAccess.PUBLIC, PlayerwarpsMessageKey.PWARP_PUBLIC);
    }

    public Result<Unit, PlayerWarpError> setPrivate(PlayerRef owner, PlayerWarpName name) {
        return apply(owner, name, WarpAccess.PRIVATE, PlayerwarpsMessageKey.PWARP_PRIVATE);
    }

    private Result<Unit, PlayerWarpError> apply(
            PlayerRef owner, PlayerWarpName name, WarpAccess access, PlayerwarpsMessageKey feedback) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(name, "name");
        Optional<PlayerWarp> warp = repository.findByName(name);
        if (warp.isEmpty() || !warp.get().owner().uuid().equals(owner.uuid())) {
            notifier.send(owner, PlayerWarpError.NOT_FOUND.messageKey(), Map.of("warp", name.value()));
            return Result.err(PlayerWarpError.NOT_FOUND);
        }
        repository.save(warp.get().withAccess(access, clock.instant()));
        notifier.send(owner, feedback, Map.of("warp", name.value()));
        return Result.ok();
    }
}
