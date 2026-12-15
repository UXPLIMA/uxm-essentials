package com.uxplima.uxmessentials.vaults.application;

import java.time.Clock;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.vaults.application.port.VaultRepository;
import com.uxplima.uxmessentials.vaults.domain.Vault;
import com.uxplima.uxmessentials.vaults.domain.VaultAmount;
import com.uxplima.uxmessentials.vaults.domain.VaultError;
import com.uxplima.uxmessentials.vaults.domain.VaultId;
import com.uxplima.uxmessentials.vaults.domain.VaultPayment;
import com.uxplima.uxmessentials.vaults.domain.VaultSize;

public final class OpenVault {

    private final VaultRepository repository;
    private final VaultAmountQuota amountQuota;
    private final VaultSizeQuota sizeQuota;
    private final VaultCharge charge;
    private final Clock clock;

    public OpenVault(
            VaultRepository repository,
            VaultAmountQuota amountQuota,
            VaultSizeQuota sizeQuota,
            VaultCharge charge,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.amountQuota = Objects.requireNonNull(amountQuota, "amountQuota");
        this.sizeQuota = Objects.requireNonNull(sizeQuota, "sizeQuota");
        this.charge = Objects.requireNonNull(charge, "charge");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Result<OpenedVault, VaultError> open(PlayerRef owner, int index) {
        Objects.requireNonNull(owner, "owner");
        VaultId id = VaultId.of(owner, index);
        VaultSize size = sizeQuota.resolve(owner);
        return repository
                .find(id)
                .map(existing -> reopen(owner, existing, size))
                .orElseGet(() -> allocate(owner, id, index, size));
    }

    private Result<OpenedVault, VaultError> reopen(PlayerRef owner, Vault existing, VaultSize size) {
        Result<Optional<VaultPayment>, VaultError> charged = charge.chargeOpen(owner);
        if (charged.isErr()) {
            return Result.err(charged.errorOrThrow());
        }
        Vault opened = existing.openedAt(size);
        if (opened != existing && !repository.update(opened, VaultRepository.Columns.SIZE)) {
            charge.giveBack(owner, charged.orElseThrow());
            return Result.err(VaultError.VAULT_UNKNOWN);
        }
        return Result.ok(new OpenedVault(opened, charge.openFee(owner, charged.orElseThrow())));
    }

    private Result<OpenedVault, VaultError> allocate(PlayerRef owner, VaultId id, int index, VaultSize size) {
        VaultAmount amount = amountQuota.resolve(owner);
        if (!amount.allows(index)) {
            return Result.err(VaultError.AMOUNT_EXCEEDED);
        }
        Result<VaultCharge.Allocation, VaultError> charged = charge.chargeAllocate(owner);
        if (charged.isErr()) {
            return Result.err(charged.errorOrThrow());
        }
        VaultCharge.Allocation paid = charged.orElseThrow();
        Vault allocated =
                Vault.allocate(id, size, clock.instant(), paid.vaultCost().orElse(null));
        boolean created;
        try {
            created = repository.create(allocated);
        } catch (RuntimeException failure) {
            return afterFailedCreate(owner, allocated, paid, size, failure);
        }
        if (created) {
            return Result.ok(new OpenedVault(allocated, openFee(owner, paid)));
        }
        charge.giveBack(owner, paid.taken());
        return repository
                .find(id)
                .map(stored ->
                        Result.<OpenedVault, VaultError>ok(new OpenedVault(stored.openedAt(size), VaultOpenFee.free())))
                .orElseGet(() -> Result.err(VaultError.VAULT_UNKNOWN));
    }

    private Result<OpenedVault, VaultError> afterFailedCreate(
            PlayerRef owner, Vault allocated, VaultCharge.Allocation paid, VaultSize size, RuntimeException failure) {
        Optional<Vault> stored;
        try {
            stored = repository.find(allocated.id());
        } catch (RuntimeException unreadable) {
            failure.addSuppressed(unreadable);
            throw failure;
        }
        if (stored.isPresent()) {
            return Result.ok(new OpenedVault(stored.get().openedAt(size), openFee(owner, paid)));
        }
        charge.giveBack(owner, paid.taken());
        throw failure;
    }

    private VaultOpenFee openFee(PlayerRef owner, VaultCharge.Allocation paid) {
        return charge.openFee(owner, paid.openFee());
    }
}
