package com.uxplima.uxmessentials.playerwarps.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpEconomy;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.ChargeError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.WarpCapability;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class WithdrawEarnings {

    private final PlayerWarpRepository repository;
    private final WarpAuthorization authorization;
    private final Notifier notifier;
    private final Optional<PlayerWarpEconomy> economy;

    public WithdrawEarnings(
            PlayerWarpRepository repository,
            WarpAuthorization authorization,
            Notifier notifier,
            Optional<PlayerWarpEconomy> economy) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.authorization = Objects.requireNonNull(authorization, "authorization");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.economy = Objects.requireNonNull(economy, "economy");
    }

    public Result<Unit, PlayerWarpError> withdraw(PlayerRef actor, PlayerWarpName name) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Optional<PlayerWarp> found = repository.findByName(name);
        if (found.isEmpty()) {
            notifier.send(actor, PlayerWarpError.NOT_FOUND.messageKey(), Map.of("warp", name.value()));
            return Result.err(PlayerWarpError.NOT_FOUND);
        }
        PlayerWarp warp = found.get();
        if (!authorization.allows(warp, actor.uuid(), WarpCapability.WITHDRAW)) {
            notifier.send(actor, PlayerWarpError.NO_PERMISSION.messageKey(), Map.of("warp", name.value()));
            return Result.err(PlayerWarpError.NO_PERMISSION);
        }
        if (economy.isEmpty()) {
            notifier.send(actor, PlayerwarpsMessageKey.PWARP_NOTHING_TO_WITHDRAW, Map.of("warp", name.value()));
            return Result.ok();
        }
        Result<Unit, ChargeError> payout = economy.get().withdraw(warp.id().orElseThrow(), warp.owner());
        if (payout.isErr()) {
            notifier.send(actor, PlayerWarpError.WITHDRAW_FAILED.messageKey(), Map.of("warp", name.value()));
            return Result.err(PlayerWarpError.WITHDRAW_FAILED);
        }
        notifier.send(actor, PlayerwarpsMessageKey.PWARP_WITHDRAWN, Map.of("warp", name.value()));
        return Result.ok();
    }
}
