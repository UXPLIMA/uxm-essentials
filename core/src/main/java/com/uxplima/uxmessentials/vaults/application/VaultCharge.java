package com.uxplima.uxmessentials.vaults.application;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.vaults.application.port.VaultEconomy;
import com.uxplima.uxmessentials.vaults.domain.VaultError;
import com.uxplima.uxmessentials.vaults.domain.VaultPayment;

public final class VaultCharge {

    private static final String BYPASS_NODE = DestinationPermissions.VAULT_FREE;

    private final Permissions permissions;
    private final Optional<VaultEconomy> economy;
    private final VaultChargeSettings settings;

    public VaultCharge(Permissions permissions, Optional<VaultEconomy> economy, VaultChargeSettings settings) {
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public Result<Allocation, VaultError> chargeAllocate(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        if (!charges(who)) {
            return Result.ok(Allocation.FREE);
        }
        VaultEconomy wallet = economy.orElseThrow();
        BigDecimal create = wallet.denominate(settings.costToCreate());
        BigDecimal open = wallet.denominate(settings.costToOpen());
        Result<Optional<VaultPayment>, VaultError> taken = take(who, create.add(open));
        if (taken.isErr()) {
            return Result.err(taken.errorOrThrow());
        }
        return Result.ok(new Allocation(taken.orElseThrow(), paymentOf(create, wallet), paymentOf(open, wallet)));
    }

    public Result<Optional<VaultPayment>, VaultError> chargeOpen(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        if (!charges(who)) {
            return Result.ok(Optional.empty());
        }
        return take(who, economy.orElseThrow().denominate(settings.costToOpen()));
    }

    public VaultOpenFee openFee(PlayerRef payer, Optional<VaultPayment> taken) {
        return new VaultOpenFee(this, payer, taken);
    }

    public boolean giveBack(PlayerRef who, Optional<VaultPayment> taken) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(taken, "taken");
        if (economy.isEmpty() || taken.isEmpty()) {
            return true;
        }
        return economy.get().deposit(who, taken.get().amount(), taken.get().currencyId());
    }

    public boolean refund(PlayerRef who, Optional<VaultPayment> paid) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(paid, "paid");
        if (economy.isEmpty() || paid.isEmpty()) {
            return true;
        }
        BigDecimal refund = paid.get().refundable(settings.refundOnDelete());
        if (refund.signum() <= 0) {
            return true;
        }
        return economy.get().deposit(who, refund, paid.get().currencyId());
    }

    private boolean charges(PlayerRef who) {
        return economy.isPresent() && !permissions.has(who, BYPASS_NODE);
    }

    private Result<Optional<VaultPayment>, VaultError> take(PlayerRef who, BigDecimal amount) {
        VaultEconomy wallet = economy.orElseThrow();
        if (amount.signum() <= 0) {
            return Result.ok(Optional.empty());
        }
        if (!wallet.withdraw(who, amount)) {
            return Result.err(VaultError.CANNOT_AFFORD);
        }
        return Result.ok(paymentOf(amount, wallet));
    }

    private static Optional<VaultPayment> paymentOf(BigDecimal amount, VaultEconomy wallet) {
        return amount.signum() > 0 ? Optional.of(new VaultPayment(amount, wallet.currencyId())) : Optional.empty();
    }

    public record Allocation(
            Optional<VaultPayment> taken, Optional<VaultPayment> vaultCost, Optional<VaultPayment> openFee) {

        public static final Allocation FREE = new Allocation(Optional.empty(), Optional.empty(), Optional.empty());

        public Allocation {
            Objects.requireNonNull(taken, "taken");
            Objects.requireNonNull(vaultCost, "vaultCost");
            Objects.requireNonNull(openFee, "openFee");
        }
    }
}
