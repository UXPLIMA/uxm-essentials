package com.uxplima.uxmessentials.playerwarps.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpPasswordStore;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.DisplayName;
import com.uxplima.uxmessentials.playerwarps.domain.IconSpec;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.ReservedWarpNames;
import com.uxplima.uxmessentials.playerwarps.domain.WarpAccess;
import com.uxplima.uxmessentials.playerwarps.domain.WarpCapability;
import com.uxplima.uxmessentials.playerwarps.domain.WarpDescription;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.warps.domain.WarpCost;

public final class EditPlayerWarp {

    private final PlayerWarpRepository repository;
    private final WarpAuthorization authorization;
    private final Notifier notifier;
    private final PlayerWarpPasswordStore passwords;
    private final Clock clock;
    private final Optional<String> recordedServer;
    private final PlayerWarpWorldLimit worldLimit;

    public EditPlayerWarp(
            PlayerWarpRepository repository,
            WarpAuthorization authorization,
            Notifier notifier,
            PlayerWarpPasswordStore passwords,
            Clock clock,
            Optional<String> recordedServer,
            PlayerWarpWorldLimit worldLimit) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.authorization = Objects.requireNonNull(authorization, "authorization");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.passwords = Objects.requireNonNull(passwords, "passwords");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.recordedServer = Objects.requireNonNull(recordedServer, "recordedServer");
        this.worldLimit = Objects.requireNonNull(worldLimit, "worldLimit");
    }

    public Result<Unit, PlayerWarpError> setDisplayName(
            PlayerRef actor, PlayerWarpName name, Optional<DisplayName> value) {
        Objects.requireNonNull(value, "value");
        return transition(
                actor,
                name,
                WarpCapability.EDIT_METADATA,
                warp -> warp.withDisplayName(value, clock.instant()),
                PlayerwarpsMessageKey.PWARP_DISPLAY_NAME_SET);
    }

    public Result<Unit, PlayerWarpError> setDescription(
            PlayerRef actor, PlayerWarpName name, Optional<WarpDescription> value) {
        Objects.requireNonNull(value, "value");
        return transition(
                actor,
                name,
                WarpCapability.EDIT_METADATA,
                warp -> warp.withDescription(value, clock.instant()),
                PlayerwarpsMessageKey.PWARP_DESCRIPTION_SET);
    }

    public Result<Unit, PlayerWarpError> setIcon(PlayerRef actor, PlayerWarpName name, Optional<IconSpec> value) {
        Objects.requireNonNull(value, "value");
        return transition(
                actor,
                name,
                WarpCapability.EDIT_METADATA,
                warp -> warp.withIcon(value, clock.instant()),
                PlayerwarpsMessageKey.PWARP_ICON_SET);
    }

    public Result<Unit, PlayerWarpError> setCategory(
            PlayerRef actor, PlayerWarpName name, Optional<String> categoryId) {
        Objects.requireNonNull(categoryId, "categoryId");
        return transition(
                actor,
                name,
                WarpCapability.EDIT_METADATA,
                warp -> warp.withCategoryId(categoryId, clock.instant()),
                PlayerwarpsMessageKey.PWARP_CATEGORY_SET);
    }

    public Result<Unit, PlayerWarpError> setAccess(PlayerRef actor, PlayerWarpName name, WarpAccess access) {
        Objects.requireNonNull(access, "access");
        return transition(
                actor,
                name,
                WarpCapability.EDIT_ACCESS,
                warp -> warp.withAccess(access, clock.instant()),
                PlayerwarpsMessageKey.PWARP_ACCESS_SET);
    }

    public Result<Unit, PlayerWarpError> setPassword(PlayerRef actor, PlayerWarpName name, String plaintext) {
        Objects.requireNonNull(plaintext, "plaintext");
        return gate(actor, name, WarpCapability.EDIT_ACCESS, warp -> {
            passwords.set(warp.id().orElseThrow(), plaintext);
            notifier.send(actor, PlayerwarpsMessageKey.PWARP_PASSWORD_SET, Map.of("warp", name.value()));
            return Result.ok();
        });
    }

    public Result<Unit, PlayerWarpError> clearPassword(PlayerRef actor, PlayerWarpName name) {
        return gate(actor, name, WarpCapability.EDIT_ACCESS, warp -> {
            passwords.clear(warp.id().orElseThrow());
            notifier.send(actor, PlayerwarpsMessageKey.PWARP_PASSWORD_CLEARED, Map.of("warp", name.value()));
            return Result.ok();
        });
    }

    public Result<Unit, PlayerWarpError> setPrice(PlayerRef actor, PlayerWarpName name, WarpCost price) {
        Objects.requireNonNull(price, "price");
        return gate(actor, name, WarpCapability.EDIT_PRICE, warp -> {
            boolean currencyChanged = !warp.price().currencyId().equals(price.currencyId());
            if (currencyChanged && !warp.earnings().isZero()) {
                notifier.send(actor, PlayerWarpError.CURRENCY_LOCKED.messageKey(), Map.of("warp", name.value()));
                return Result.err(PlayerWarpError.CURRENCY_LOCKED);
            }
            repository.save(warp.withPrice(price, clock.instant()));
            notifier.send(
                    actor,
                    PlayerwarpsMessageKey.PWARP_PRICE_SET,
                    Map.of("warp", name.value(), "price", price.amount().toPlainString()));
            return Result.ok();
        });
    }

    public Result<Unit, PlayerWarpError> moveHere(PlayerRef actor, PlayerWarpName name, Position at) {
        Objects.requireNonNull(at, "at");
        return gate(actor, name, WarpCapability.MOVE, warp -> {
            Optional<PlayerWarpError> refused = worldLimit.refusesMove(actor, warp, at.world());
            if (refused.isPresent()) {
                return Result.err(refused.get());
            }
            repository.save(warp.movedTo(at, recordedServer, clock.instant()));
            notifier.send(actor, PlayerwarpsMessageKey.PWARP_MOVED, Map.of("warp", name.value()));
            return Result.ok();
        });
    }

    public Result<Unit, PlayerWarpError> rename(PlayerRef actor, PlayerWarpName name, PlayerWarpName newName) {
        Objects.requireNonNull(newName, "newName");
        return gate(actor, name, WarpCapability.RENAME, warp -> {
            if (ReservedWarpNames.isReserved(newName)) {
                notifier.send(actor, PlayerWarpError.RESERVED_NAME.messageKey(), Map.of("warp", newName.value()));
                return Result.err(PlayerWarpError.RESERVED_NAME);
            }
            if (!newName.equals(name) && repository.existsByName(newName)) {
                notifier.send(actor, PlayerWarpError.NAME_TAKEN.messageKey(), Map.of("warp", newName.value()));
                return Result.err(PlayerWarpError.NAME_TAKEN);
            }
            repository.save(warp.renamed(newName, clock.instant()));
            notifier.send(actor, PlayerwarpsMessageKey.PWARP_RENAMED, Map.of("warp", newName.value()));
            return Result.ok();
        });
    }

    private Result<Unit, PlayerWarpError> transition(
            PlayerRef actor,
            PlayerWarpName name,
            WarpCapability capability,
            UnaryOperator<PlayerWarp> change,
            PlayerwarpsMessageKey feedback) {
        return gate(actor, name, capability, warp -> {
            repository.save(change.apply(warp));
            notifier.send(actor, feedback, Map.of("warp", name.value()));
            return Result.ok();
        });
    }

    private Result<Unit, PlayerWarpError> gate(
            PlayerRef actor,
            PlayerWarpName name,
            WarpCapability capability,
            Function<PlayerWarp, Result<Unit, PlayerWarpError>> body) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Optional<PlayerWarp> found = repository.findByName(name);
        if (found.isEmpty()) {
            notifier.send(actor, PlayerWarpError.NOT_FOUND.messageKey(), Map.of("warp", name.value()));
            return Result.err(PlayerWarpError.NOT_FOUND);
        }
        PlayerWarp warp = found.get();
        if (!authorization.allows(warp, actor.uuid(), capability)) {
            notifier.send(actor, PlayerWarpError.NO_PERMISSION.messageKey(), Map.of("warp", name.value()));
            return Result.err(PlayerWarpError.NO_PERMISSION);
        }
        return body.apply(warp);
    }
}
