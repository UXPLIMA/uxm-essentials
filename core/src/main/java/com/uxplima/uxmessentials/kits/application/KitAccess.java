package com.uxplima.uxmessentials.kits.application;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.kits.application.port.KitClaimStore;
import com.uxplima.uxmessentials.kits.application.port.KitEconomy;
import com.uxplima.uxmessentials.kits.application.port.KitStockStore;
import com.uxplima.uxmessentials.kits.application.port.KitUnlockStore;
import com.uxplima.uxmessentials.kits.application.port.RequirementEvaluator;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.kits.domain.KitError;
import com.uxplima.uxmessentials.shared.application.permission.ContentPermissions;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns.CooldownKind;
import com.uxplima.uxmessentials.shared.application.port.Cooldowns.CooldownStartPhase;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class KitAccess {

    private static final String COOLDOWN_BYPASS_NODE = ContentPermissions.KIT_COOLDOWN_BYPASS;

    private final Permissions permissions;
    private final Cooldowns cooldowns;
    private final KitClaimStore claims;
    private final Optional<KitEconomy> economy;
    private final Optional<RequirementEvaluator> requirements;
    private final Optional<KitStockStore> stock;
    private final Optional<KitUnlockStore> unlocks;

    public KitAccess(Permissions permissions, Cooldowns cooldowns, KitClaimStore claims, Optional<KitEconomy> economy) {
        this(permissions, cooldowns, claims, economy, Optional.empty());
    }

    public KitAccess(
            Permissions permissions,
            Cooldowns cooldowns,
            KitClaimStore claims,
            Optional<KitEconomy> economy,
            Optional<RequirementEvaluator> requirements) {
        this(permissions, cooldowns, claims, economy, requirements, Optional.empty());
    }

    public KitAccess(
            Permissions permissions,
            Cooldowns cooldowns,
            KitClaimStore claims,
            Optional<KitEconomy> economy,
            Optional<RequirementEvaluator> requirements,
            Optional<KitStockStore> stock) {
        this(permissions, cooldowns, claims, economy, requirements, stock, Optional.empty());
    }

    public KitAccess(
            Permissions permissions,
            Cooldowns cooldowns,
            KitClaimStore claims,
            Optional<KitEconomy> economy,
            Optional<RequirementEvaluator> requirements,
            Optional<KitStockStore> stock,
            Optional<KitUnlockStore> unlocks) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.claims = Objects.requireNonNull(claims, "claims");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.requirements = Objects.requireNonNull(requirements, "requirements");
        this.stock = Objects.requireNonNull(stock, "stock");
        this.unlocks = Objects.requireNonNull(unlocks, "unlocks");
    }

    public Result<Unit, KitError> admit(PlayerRef who, KitDefinition kit) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kit, "kit");
        Result<Unit, KitError> gated = admissible(who, kit);
        if (gated.isErr()) {
            return gated;
        }
        return reserveStockAndCharge(who, kit);
    }

    public Result<Unit, KitError> admissible(PlayerRef who, KitDefinition kit) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kit, "kit");
        if (kit.requiresPermission() && !permissions.has(who, permissionNode(kit))) {
            return Result.err(KitError.NO_PERMISSION);
        }
        if (kit.isOneTime() && !permissions.has(who, COOLDOWN_BYPASS_NODE)) {
            if (!claims.ready(who)) {
                return Result.err(KitError.LOADING);
            }
            if (claims.hasClaimed(who, kit.id())) {
                return Result.err(KitError.ALREADY_CLAIMED);
            }
        }
        if (cooldowns.check(who, cooldownKind(who, kit)).isErr()) {
            return Result.err(claims.ready(who) ? KitError.ON_COOLDOWN : KitError.LOADING);
        }
        if (!meetsRequirements(who, kit)) {
            return Result.err(KitError.REQUIREMENTS_NOT_MET);
        }
        return Result.ok();
    }

    public Duration cooldownLeft(PlayerRef who, KitDefinition kit) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kit, "kit");
        return cooldowns.check(who, cooldownKind(who, kit)).asError().orElse(Duration.ZERO);
    }

    public Result<Unit, KitError> reserveAndCharge(PlayerRef who, KitDefinition kit) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kit, "kit");
        return reserveStockAndCharge(who, kit);
    }

    private Result<Unit, KitError> reserveStockAndCharge(PlayerRef who, KitDefinition kit) {
        if (!reserveStock(kit)) {
            return Result.err(KitError.OUT_OF_STOCK);
        }
        Result<Unit, KitError> charged = charge(who, kit);
        if (charged.isErr()) {
            releaseStock(kit);
        }
        return charged;
    }

    private boolean reserveStock(KitDefinition kit) {
        if (!kit.hasStockLimit()) {
            return true;
        }
        return stock.map(store -> store.tryConsume(kit.id(), kit.stockLimit())).orElse(true);
    }

    private void releaseStock(KitDefinition kit) {
        if (kit.hasStockLimit()) {
            stock.ifPresent(store -> store.release(kit.id()));
        }
    }

    public boolean meetsRequirements(PlayerRef who, KitDefinition kit) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kit, "kit");
        if (!kit.hasRequirements()) {
            return true;
        }
        return requirements
                .map(evaluator -> evaluator.passesAll(who, kit.requirements()))
                .orElse(false);
    }

    public boolean meetsRequirement(PlayerRef who, com.uxplima.uxmessentials.kits.domain.KitRequirement requirement) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(requirement, "requirement");
        return requirements.map(evaluator -> evaluator.passes(who, requirement)).orElse(false);
    }

    public void recordClaim(PlayerRef who, KitDefinition kit) {
        cooldowns.stamp(who, cooldownKind(who, kit));
        if (kit.isOneTime()) {
            claims.markClaimed(who, kit.id());
        }
        if (kit.unlockOnce()) {
            unlocks.ifPresent(store -> store.markUnlocked(who, kit.id()));
        }
    }

    public boolean claimsBeforeGrant(PlayerRef who, KitDefinition kit) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kit, "kit");
        return kit.isOneTime() && !permissions.has(who, COOLDOWN_BYPASS_NODE);
    }

    public java.util.concurrent.CompletableFuture<Boolean> acquireOneTime(PlayerRef who, KitDefinition kit) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kit, "kit");
        return claims.acquire(who, kit.id());
    }

    public void releaseOneTime(PlayerRef who, KitDefinition kit) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kit, "kit");
        claims.release(who, kit.id());
    }

    public Result<Unit, java.time.Duration> remaining(PlayerRef who, KitDefinition kit) {
        return cooldowns.check(who, cooldownKind(who, kit));
    }

    private Result<Unit, KitError> charge(PlayerRef who, KitDefinition kit) {
        com.uxplima.uxmessentials.kits.domain.KitCost cost = effectiveCost(who, kit);
        if (cost.isFree() || economy.isEmpty() || alreadyUnlocked(who, kit)) {
            return Result.ok();
        }
        KitEconomy provider = economy.get();
        if (!provider.withdraw(who, cost.amount(), cost.currencyId())) {
            return Result.err(KitError.CANNOT_AFFORD);
        }
        return Result.ok();
    }

    private boolean alreadyUnlocked(PlayerRef who, KitDefinition kit) {
        return kit.unlockOnce()
                && unlocks.map(store -> store.hasUnlocked(who, kit.id())).orElse(false);
    }

    private CooldownKind cooldownKind(PlayerRef who, KitDefinition kit) {
        long seconds = resolveCooldownSeconds(who, kit);
        return CooldownKind.scoped("kit", "kit." + kit.id().value(), seconds, CooldownStartPhase.TELEPORT);
    }

    public static String permissionNode(KitDefinition kit) {
        Objects.requireNonNull(kit, "kit");
        return kit.customPermission()
                .orElseGet(() -> ContentPermissions.kit(kit.id().value()));
    }

    public boolean hasPermission(PlayerRef who, KitDefinition kit) {
        return !kit.requiresPermission() || permissions.has(who, permissionNode(kit));
    }

    public KitDefinition resolveVariant(PlayerRef who, KitDefinition kit) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(kit, "kit");
        for (com.uxplima.uxmessentials.kits.domain.KitVariant variant : kit.variants()) {
            if (permissions.has(who, variant.permission())) {
                return applyVariant(kit, variant);
            }
        }
        return kit;
    }

    private KitDefinition applyVariant(KitDefinition kit, com.uxplima.uxmessentials.kits.domain.KitVariant variant) {
        KitDefinition resolved = kit.withItems(variant.items());
        if (variant.cooldown().isPresent()) {
            resolved = resolved.withCooldown(variant.cooldown().get());
        }
        if (variant.cost().isPresent()) {
            resolved = resolved.withCost(variant.cost().get());
        }
        return resolved;
    }

    private com.uxplima.uxmessentials.kits.domain.KitCost effectiveCost(PlayerRef who, KitDefinition kit) {
        return resolveVariant(who, kit).cost();
    }

    public boolean hasClaimedOneTime(PlayerRef who, KitDefinition kit) {
        return kit.isOneTime() && claims.hasClaimed(who, kit.id()) && !permissions.has(who, COOLDOWN_BYPASS_NODE);
    }

    public boolean isOnCooldown(PlayerRef who, KitDefinition kit) {
        return cooldowns.check(who, cooldownKind(who, kit)).isErr();
    }

    public boolean isOutOfStock(KitDefinition kit) {
        Objects.requireNonNull(kit, "kit");
        if (!kit.hasStockLimit()) {
            return false;
        }
        return stock.map(store -> store.claimed(kit.id()) >= kit.stockLimit()).orElse(false);
    }

    public boolean canAfford(PlayerRef who, KitDefinition kit) {
        com.uxplima.uxmessentials.kits.domain.KitCost cost = effectiveCost(who, kit);
        if (cost.isFree() || economy.isEmpty() || alreadyUnlocked(who, kit)) {
            return true;
        }
        return economy.get().canAfford(who, cost.amount(), cost.currencyId());
    }

    private long resolveCooldownSeconds(PlayerRef who, KitDefinition kit) {
        long shortest = resolveVariant(who, kit).cooldownSeconds();
        if (kit.permissionCooldowns().isEmpty()) {
            return shortest;
        }
        for (java.util.Map.Entry<String, java.time.Duration> entry :
                kit.permissionCooldowns().entrySet()) {
            String group = entry.getKey();
            if (permissions.has(who, ContentPermissions.kitCooldown(group))) {
                long durationSecs = entry.getValue().toSeconds();
                if (durationSecs < shortest) {
                    shortest = durationSecs;
                }
            }
        }
        return shortest;
    }
}
