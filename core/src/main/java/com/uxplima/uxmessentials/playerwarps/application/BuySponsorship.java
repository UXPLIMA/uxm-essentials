package com.uxplima.uxmessentials.playerwarps.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpEconomy;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.Sponsorship;
import com.uxplima.uxmessentials.playerwarps.domain.WarpCapability;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BuySponsorship {

    private final PlayerWarpRepository repository;
    private final WarpAuthorization authorization;
    private final Optional<PlayerWarpEconomy> economy;
    private final Notifier notifier;
    private final SponsorConfig config;
    private final Clock clock;

    public BuySponsorship(
            PlayerWarpRepository repository,
            WarpAuthorization authorization,
            Optional<PlayerWarpEconomy> economy,
            Notifier notifier,
            SponsorConfig config,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.authorization = Objects.requireNonNull(authorization, "authorization");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.config = Objects.requireNonNull(config, "config");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Result<Unit, PlayerWarpError> buy(PlayerRef actor, PlayerWarpName name, int days) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Optional<PlayerWarp> found = repository.findByName(name);
        if (found.isEmpty()) {
            return refuse(actor, name, PlayerWarpError.NOT_FOUND);
        }
        PlayerWarp warp = found.get();
        if (!authorization.allows(warp, actor.uuid(), WarpCapability.SPONSOR)) {
            return refuse(actor, name, PlayerWarpError.NO_PERMISSION);
        }
        PlayerWarpId id = warp.id().orElseThrow(() -> new IllegalStateException("sponsor needs a saved warp id"));
        Instant now = clock.instant();
        if (repository.sponsorCooldownUntil(id).map(now::isBefore).orElse(false)) {
            return refuse(actor, name, PlayerWarpError.SPONSOR_COOLDOWN);
        }
        if (repository.activeSponsorCount(actor, now) >= config.maxConcurrentPerPlayer()) {
            return refuse(actor, name, PlayerWarpError.SPONSOR_LIMIT);
        }
        OptionalInt slot = freeSlot(repository.activeSponsorSlots(now));
        if (slot.isEmpty()) {
            return refuse(actor, name, PlayerWarpError.SPONSOR_FULL);
        }
        return commit(actor, warp, name, slot.getAsInt(), days, now);
    }

    private Result<Unit, PlayerWarpError> commit(
            PlayerRef actor, PlayerWarp warp, PlayerWarpName name, int slot, int days, Instant now) {
        boolean charged = economy.map(e -> e.chargeOwner(actor, config.price(), config.currencyId())
                        .isOk())
                .orElse(false);
        if (!charged) {
            return refuse(actor, name, PlayerWarpError.CANNOT_AFFORD);
        }
        int term = Math.max(1, Math.min(days, config.durationDays()));
        Instant until = now.plus(Duration.ofDays(term));
        repository.save(warp.withSponsorship(Optional.of(new Sponsorship(until, slot)), now));
        notifier.send(
                actor,
                PlayerwarpsMessageKey.PWARP_SPONSORED,
                Map.of("warp", name.value(), "days", Integer.toString(term)));
        return Result.ok();
    }

    private OptionalInt freeSlot(Set<Integer> occupied) {
        for (int slot = 0; slot < config.slots(); slot++) {
            if (!occupied.contains(slot)) {
                return OptionalInt.of(slot);
            }
        }
        return OptionalInt.empty();
    }

    private Result<Unit, PlayerWarpError> refuse(PlayerRef actor, PlayerWarpName name, PlayerWarpError error) {
        notifier.send(actor, error.messageKey(), Map.of("warp", name.value()));
        return Result.err(error);
    }
}
