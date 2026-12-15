package com.uxplima.uxmessentials.playerwarps.application;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpEconomy;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.ChargeError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.RentState;
import com.uxplima.uxmessentials.playerwarps.domain.WarpStatus;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SettleRent {

    private final PlayerWarpRepository repository;
    private final PlayerWarpEconomy economy;
    private final RentPolicy policy;
    private final RentConfig config;
    private final Clock clock;

    public SettleRent(
            PlayerWarpRepository repository,
            PlayerWarpEconomy economy,
            RentPolicy policy,
            RentConfig config,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.config = Objects.requireNonNull(config, "config");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public RentOutcome settle(PlayerWarp warp) {
        Objects.requireNonNull(warp, "warp");
        if (!config.enabled() || config.isExempt(warp)) {
            return RentOutcome.UNCHANGED;
        }
        Optional<RentState> maybeRent = warp.rent();
        if (maybeRent.isEmpty()) {
            return RentOutcome.UNCHANGED;
        }
        RentState rent = maybeRent.get();
        Instant now = clock.instant();
        return switch (policy.decide(warp.status(), rent, now, config)) {
            case DUE -> charge(warp, rent, now, true);
            case RETRY -> charge(warp, rent, now, false);
            case ARCHIVE -> archive(warp, now);
            case NONE -> RentOutcome.UNCHANGED;
        };
    }

    private RentOutcome charge(PlayerWarp warp, RentState rent, Instant now, boolean due) {
        PlayerWarpId id = warp.id().orElseThrow(() -> new IllegalStateException("rent settle needs a saved warp id"));
        Result<Unit, ChargeError> result = economy.collectRent(id, warp.owner(), config.amount(), config.currencyId());
        if (result.isOk()) {
            return renew(warp, rent, now, due);
        }
        return due ? suspend(warp, rent, now) : RentOutcome.UNCHANGED;
    }

    private RentOutcome renew(PlayerWarp warp, RentState rent, Instant now, boolean due) {
        Instant base = rent.paidUntil().isAfter(now) ? rent.paidUntil() : now;
        RentState renewed = new RentState(base.plus(config.period()), Optional.empty(), Optional.empty());
        PlayerWarp saved = warp.withStatus(WarpStatus.ACTIVE, now).withRent(renewed, now);
        repository.save(saved);
        saved.id().ifPresent(id -> repository.markRentReminded(id, 0));
        return due ? RentOutcome.RENEWED : RentOutcome.RESTORED;
    }

    private RentOutcome suspend(PlayerWarp warp, RentState rent, Instant now) {
        RentState suspended = new RentState(rent.paidUntil(), Optional.of(now), Optional.of(now.plus(config.grace())));
        repository.save(warp.withStatus(WarpStatus.SUSPENDED, now).withRent(suspended, now));
        return RentOutcome.SUSPENDED;
    }

    private RentOutcome archive(PlayerWarp warp, Instant now) {
        repository.save(warp.withStatus(WarpStatus.ARCHIVED, now));
        return RentOutcome.ARCHIVED;
    }
}
